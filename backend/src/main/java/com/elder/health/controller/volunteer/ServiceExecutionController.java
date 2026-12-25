package com.elder.health.controller.volunteer;

import com.elder.health.common.result.Result;
import com.elder.health.common.exception.BusinessException;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;
import java.math.BigDecimal;
import java.math.RoundingMode;
import com.elder.health.entity.*;
import com.elder.health.service.*;
import com.elder.health.service.impl.HealthMonitorService;
import lombok.extern.slf4j.Slf4j;
import com.elder.health.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/volunteer/service")
@RequiredArgsConstructor
@Slf4j
public class ServiceExecutionController {

    private final TaskAssignmentService taskAssignmentService;
    private final TaskServiceRecordService taskServiceRecordService;
    private final ServiceTaskService serviceTaskService;
    private final HealthVitalSignsService healthVitalSignsService;
    private final HealthMedicationRecordService healthMedicationRecordService;
    private final HealthMedicationService healthMedicationService;
    private final VolunteerInfoService volunteerInfoService;
    private final VolunteerServiceHoursService volunteerServiceHoursService;
    private final NotificationService notificationService;
    private final FamilyBindingService familyBindingService;
    private final HealthMonitorService healthMonitorService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /** 锁定当前志愿者的进行中任务，防止越权和并发重复提交。 */
    private TaskAssignment requireActiveAssignment(Long assignmentId) {
        VolunteerInfo volunteer = volunteerInfoService.findByUserId(getCurrentUser().getUserId());
        if (volunteer == null) throw new BusinessException(403, "志愿者资料不存在");
        TaskAssignment assignment = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getId, assignmentId).last("FOR UPDATE").one();
        if (assignment == null) throw new BusinessException(404, "指派任务不存在");
        if (!Objects.equals(assignment.getVolunteerId(), volunteer.getId())) {
            throw new BusinessException(403, "不能操作其他志愿者的任务");
        }
        if (!"IN_PROGRESS".equals(assignment.getStatus())) {
            throw new BusinessException(409, "任务当前状态不允许此操作");
        }
        ServiceTask task = serviceTaskService.getById(assignment.getTaskId());
        if (task == null || "CANCELLED".equals(task.getStatus())) {
            throw new BusinessException(409, "任务不存在或已取消");
        }
        return assignment;
    }

    /** 保存签到时间及可选现场照片。 */
    @Transactional
    @PostMapping("/{assignmentId}/checkin")
    public Result checkin(@PathVariable Long assignmentId,
                          @RequestParam(required = false) String photo) {
        UserPrincipal user = getCurrentUser();
        TaskAssignment assignment = requireActiveAssignment(assignmentId);
        TaskServiceRecord sr = taskServiceRecordService.lambdaQuery()
                .eq(TaskServiceRecord::getAssignmentId, assignmentId)
                .one();
        if (sr != null && sr.getCheckinTime() != null) throw new BusinessException(409, "任务已签到，请勿重复提交");
        if (assignment.getAcceptedAt() == null) assignment.setAcceptedAt(LocalDateTime.now());
        assignment.setUpdatedAt(LocalDateTime.now());
        taskAssignmentService.updateById(assignment);
        if (sr == null) {
            sr = new TaskServiceRecord();
            sr.setAssignmentId(assignmentId);
            sr.setTaskId(assignment.getTaskId());
            VolunteerInfo v = volunteerInfoService.findByUserId(user.getUserId());
            if (v != null) sr.setVolunteerId(v.getId());
            sr.setCreatedAt(LocalDateTime.now());
        }
        sr.setCheckinTime(LocalDateTime.now());
        if (photo != null && !photo.isBlank()) sr.setCheckinPhoto(photo);
        taskServiceRecordService.saveOrUpdate(sr);

        return Result.success("签到成功");
    }

    /**
     * 已签到任务签退，记录时长并进入完成或结算流程。
     */
    @Transactional
    @PostMapping("/{assignmentId}/checkout")
    public Result<TaskServiceRecord> checkout(@PathVariable Long assignmentId,
                                              @RequestParam(required = false) String photo) {
        UserPrincipal user = getCurrentUser();
        TaskAssignment assignment = requireActiveAssignment(assignmentId);

        VolunteerInfo volunteer = volunteerInfoService.findByUserId(user.getUserId());
        if (volunteer == null) {
            return Result.error("Volunteer profile not found");
        }

        ServiceTask task = serviceTaskService.getById(assignment.getTaskId());
        if (task == null) return Result.error("任务不存在");

        TaskServiceRecord sr = taskServiceRecordService.lambdaQuery()
                .eq(TaskServiceRecord::getAssignmentId, assignmentId)
                .one();
        if (sr == null || sr.getCheckinTime() == null) throw new BusinessException(409, "请先签到再签退");
        if (sr.getCheckoutTime() != null) throw new BusinessException(409, "任务已签退，请勿重复提交");
        sr.setCheckoutTime(LocalDateTime.now());
        if (photo != null && !photo.isBlank()) sr.setCheckoutPhoto(photo);
        // 计算服务时长(分钟)
        if (sr.getCheckinTime() != null) {
            long minutes = Math.max(0, java.time.Duration.between(sr.getCheckinTime(), sr.getCheckoutTime()).toMinutes());
            sr.setServiceDuration((int) minutes);
        }
        taskServiceRecordService.saveOrUpdate(sr);

        // 有偿任务签退后进入「待确认完成」，公益任务直接完成
        boolean isPaid = "PAID".equalsIgnoreCase(task.getTaskType());
        String nextStatus = isPaid ? "WAIT_CONFIRM" : "COMPLETED";

        assignment.setStatus(nextStatus);
        assignment.setUpdatedAt(LocalDateTime.now());
        taskAssignmentService.updateById(assignment);

        task.setStatus(nextStatus);
        if (!isPaid) {
            task.setCompletedAt(LocalDateTime.now());
        }
        task.setUpdatedAt(LocalDateTime.now());
        if (sr.getServiceDuration() != null) {
            task.setActualHours(BigDecimal.valueOf(sr.getServiceDuration()).divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP));
        }
        serviceTaskService.updateById(task);

        // 有偿任务：通知长者家属，志愿者已完成服务
        if (isPaid) {
            notifyFamilyTaskCompleted(task, user.getUserId());
        }

        // 更新志愿者累计数据
        if (sr.getServiceDuration() != null) {
            java.math.BigDecimal hours = BigDecimal.valueOf(sr.getServiceDuration()).divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
            volunteerInfoService.update(new UpdateWrapper<VolunteerInfo>()
                    .eq("id", volunteer.getId())
                    .setSql("total_hours = COALESCE(total_hours, 0) + " + hours.toPlainString())
                    .setSql("total_tasks = COALESCE(total_tasks, 0) + 1"));

            // 插入/更新志愿服务时长记录
            VolunteerServiceHours vsh = volunteerServiceHoursService.lambdaQuery()
                    .eq(VolunteerServiceHours::getVolunteerId, volunteer.getId())
                    .eq(VolunteerServiceHours::getTaskId, assignment.getTaskId())
                    .one();
            if (vsh == null) {
                vsh = new VolunteerServiceHours();
                vsh.setVolunteerId(volunteer.getId());
                vsh.setTaskId(assignment.getTaskId());
                vsh.setCreatedAt(LocalDateTime.now());
            }
            vsh.setHours(hours);
            vsh.setType("SERVICE");
            vsh.setDescription(task.getTitle());
            vsh.setRecordDate(LocalDate.now());
            volunteerServiceHoursService.saveOrUpdate(vsh);
        }

        return Result.success("签退成功", sr);
    }

    /**
     * 协助记录老年人的生命体征
     */
    @Transactional
    @PostMapping("/{assignmentId}/assist-vitals")
    public Result<HealthVitalSigns> assistVitals(@PathVariable Long assignmentId,
                                                 @RequestBody HealthVitalSigns vitals) {
        UserPrincipal user = getCurrentUser();
        TaskAssignment assignment = requireActiveAssignment(assignmentId);
        ServiceTask task = serviceTaskService.getById(assignment.getTaskId());
        vitals.setId(null);
        vitals.setElderId(task.getElderId());
        vitals.setSource("VOLUNTEER_ASSIST");
        vitals.setOperatorId(user.getUserId());
        String type = vitals.getType();
        if ("BP".equals(type)) {
            if (vitals.getSystolic() == null || vitals.getDiastolic() == null) throw new BusinessException(400, "请填写收缩压和舒张压");
            vitals.setValue(vitals.getSystolic() + "/" + vitals.getDiastolic());
        } else if ("GLU".equals(type)) {
            if (vitals.getBloodSugar() == null) throw new BusinessException(400, "请填写血糖值");
            vitals.setValue(vitals.getBloodSugar().toPlainString());
        } else if ("HR".equals(type)) {
            if (vitals.getHeartRate() == null) throw new BusinessException(400, "请填写心率值");
            vitals.setValue(vitals.getHeartRate().toString());
        } else {
            throw new BusinessException(400, "不支持的辅助体征类型");
        }
        vitals.setRecordedAt(LocalDateTime.now());
        vitals.setCreatedAt(LocalDateTime.now());
        if (!healthVitalSignsService.save(vitals)) throw new BusinessException("保存生命体征失败");
        if ("BP".equals(type)) healthMonitorService.checkBloodPressure(vitals);
        else if ("GLU".equals(type)) healthMonitorService.checkBloodSugar(vitals);
        else healthMonitorService.checkHeartRate(vitals);
        return Result.success("生命体征记录成功", vitals);
    }

    /**
     * 上报异常
     */
    @Transactional
    @PostMapping("/{assignmentId}/anomaly")
    public Result reportAnomaly(@PathVariable Long assignmentId,
                                @RequestParam String desc) {
        requireActiveAssignment(assignmentId);
        if (desc == null || desc.isBlank() || desc.length() > 1000) throw new BusinessException(400, "请填写1000字以内的异常说明");
        TaskServiceRecord sr = taskServiceRecordService.lambdaQuery()
                .eq(TaskServiceRecord::getAssignmentId, assignmentId)
                .one();
        if (sr == null || sr.getCheckinTime() == null || sr.getCheckoutTime() != null) return Result.error("只能在签到后、签退前上报异常");
        sr.setAnomalyFlag(1);
        sr.setAnomalyDesc(desc.trim());
        taskServiceRecordService.updateById(sr);
        return Result.success("异常已上报");
    }

    /**
     * 辅助药物
     */
    @Transactional
    @PostMapping("/{assignmentId}/assist-medication")
    public Result<HealthMedicationRecord> assistMedication(@PathVariable Long assignmentId,
                                                            @RequestParam Long medicationId,
                                                            @RequestParam Long elderId) {
        UserPrincipal user = getCurrentUser();
        TaskAssignment assignment = requireActiveAssignment(assignmentId);
        ServiceTask task = serviceTaskService.getById(assignment.getTaskId());
        HealthMedication medication = healthMedicationService.getById(medicationId);
        if (!Objects.equals(task.getElderId(), elderId) || medication == null
                || !Objects.equals(medication.getElderId(), elderId)) return Result.error(403, "药品或长者与当前服务不匹配");
        HealthMedicationRecord record = healthMedicationRecordService.punchCard(
                medicationId, elderId, user.getUserId(), "VOLUNTEER_ASSIST");
        return Result.success("用药打卡成功", record);
    }

    /**
     * 志愿者完成有偿服务后，通知该长者的家属（用于首页「最近通知」快捷进入确认/付款）
     */
    private void notifyFamilyTaskCompleted(ServiceTask task, Long volunteerUserId) {
        if (task.getElderId() == null) return;
        try {
            List<FamilyBinding> bindings = familyBindingService.lambdaQuery()
                    .eq(FamilyBinding::getElderId, task.getElderId())
                    .eq(FamilyBinding::getAuditStatus, "APPROVED")
                    .list();
            for (FamilyBinding b : bindings) {
                Notification n = new Notification();
                n.setUserId(b.getFamilyUserId());
                n.setTitle("志愿者已完成服务");
                n.setContent("志愿者已完成「" + task.getTitle() + "」，请前往确认并付款");
                n.setNotifyType("TASK_COMPLETED");
                n.setRelatedId(task.getId());
                n.setRelatedType("TASK");
                n.setPriority("NORMAL");
                n.setIsRead(0);
                n.setSenderId(volunteerUserId);
                n.setCreatedAt(LocalDateTime.now());
                if (!notificationService.save(n)) log.warn("保存服务完成通知失败，taskId={}, receiverId={}", task.getId(), b.getFamilyUserId());
            }
        } catch (Exception e) {
            log.warn("发送服务完成通知失败，taskId={}, volunteerUserId={}", task.getId(), volunteerUserId, e);
        }
    }
}
