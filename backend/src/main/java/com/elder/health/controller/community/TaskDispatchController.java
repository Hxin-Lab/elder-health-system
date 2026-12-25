package com.elder.health.controller.community;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.entity.*;
import com.elder.health.service.CommunityAdminService;
import com.elder.health.service.ServiceTaskService;
import com.elder.health.service.TaskAssignmentService;
import com.elder.health.service.VolunteerInfoService;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/community/tasks")
@RequiredArgsConstructor
public class TaskDispatchController {

    private final ServiceTaskService serviceTaskService;
    private final TaskAssignmentService taskAssignmentService;
    private final VolunteerInfoService volunteerInfoService;
    private final CommunityAdminService communityAdminService;
    private final SysUserService sysUserService;
    private final ElderInfoService elderInfoService;
    private final TaskServiceRecordService taskServiceRecordService;
    private final ServiceEvaluationService serviceEvaluationService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    private Long getCurrentCommunityId() {
        UserPrincipal user = getCurrentUser();
        LambdaQueryWrapper<CommunityAdmin> wrapper = new LambdaQueryWrapper<CommunityAdmin>()
                .eq(CommunityAdmin::getUserId, user.getUserId());
        CommunityAdmin admin = communityAdminService.getOne(wrapper);
        return admin != null ? admin.getCommunityId() : null;
    }

    /**
     * 分页获取任务信息
     */
    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> listTasks(@RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long pageSize,
                                             @RequestParam(required = false) String taskType,
                                             @RequestParam(required = false) String status) {
        UserPrincipal currentUser = getCurrentUser();
        LambdaQueryWrapper<ServiceTask> wrapper = new LambdaQueryWrapper<ServiceTask>();
        if (!currentUser.isSuperAdmin()) {
            Long communityId = getCurrentCommunityId();
            if (communityId != null) {
                wrapper.eq(ServiceTask::getCommunityId, communityId);
            }
        }
        if (taskType != null && !taskType.isBlank()) {
            wrapper.eq(ServiceTask::getTaskType, taskType);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(ServiceTask::getStatus, status);
        }
        wrapper.orderByDesc(ServiceTask::getCreatedAt);

        Page<ServiceTask> taskPage = serviceTaskService.page(new Page<>(page, pageSize), wrapper);

        // 封装数据
        List<Map<String, Object>> records = taskPage.getRecords().stream().map(t -> {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("title", t.getTitle());
            m.put("serviceType", t.getServiceType());
            m.put("taskType", t.getTaskType());
            m.put("description", t.getDescription());
            m.put("status", t.getStatus());
            m.put("location", t.getLocation());
            m.put("elderId", t.getElderId());
            m.put("requiredStart", t.getRequiredStart());
            m.put("scheduledTime", t.getRequiredStart());
            m.put("completedTime", t.getCompletedAt());
            m.put("estimatedHours", t.getEstimatedHours());
            m.put("actualHours", t.getActualHours());
            m.put("volunteerNum", t.getVolunteerNum());
            m.put("fee", t.getFee());
            m.put("paymentMethod", t.getPaymentMethod());
            m.put("paidAt", t.getPaidAt());
            m.put("settledAt", t.getSettledAt());
            m.put("payerId", t.getPayerId());
            m.put("emergencyLevel", t.getEmergencyLevel());
            m.put("requiredEnd", t.getRequiredEnd());
            m.put("cancelReason", t.getCancelReason());
            m.put("createdAt", t.getCreatedAt());
            m.put("taskSource", t.getTaskSource());
            m.put("requesterType", t.getRequesterType());

            // 异常信息(从service_record取)
            TaskServiceRecord asr = taskServiceRecordService.lambdaQuery()
                    .eq(TaskServiceRecord::getTaskId, t.getId())
                    .orderByDesc(TaskServiceRecord::getCreatedAt)
                    .last("LIMIT 1").one();
            m.put("anomalyFlag", asr != null && asr.getAnomalyFlag() != null && asr.getAnomalyFlag() == 1);
            m.put("anomalyDesc", asr != null ? asr.getAnomalyDesc() : null);
            m.put("checkinTime", asr != null ? asr.getCheckinTime() : null);
            m.put("checkinPhoto", asr != null ? asr.getCheckinPhoto() : null);
            m.put("checkoutTime", asr != null ? asr.getCheckoutTime() : null);
            m.put("checkoutPhoto", asr != null ? asr.getCheckoutPhoto() : null);

            // 评价
            ServiceEvaluation eval = serviceEvaluationService.lambdaQuery()
                    .eq(ServiceEvaluation::getTaskId, t.getId())
                    .orderByDesc(ServiceEvaluation::getCreatedAt)
                    .last("LIMIT 1").one();
            m.put("evalRating", eval != null ? eval.getRating() : null);
            m.put("evalContent", eval != null ? eval.getContent() : null);
            m.put("evalImages", eval != null ? eval.getImages() : null);

            // 长者姓名
            if (t.getElderId() != null) {
                com.elder.health.entity.ElderInfo elder = elderInfoService.getById(t.getElderId());
                if (elder != null) {
                    SysUser eu = sysUserService.getById(elder.getUserId());
                    m.put("elderName", eu != null ? eu.getRealName() : "");
                } else {
                    m.put("elderName", "");
                }
            } else {
                m.put("elderName", "");
            }

            // 志愿者/指派信息
            TaskAssignment assign = taskAssignmentService.lambdaQuery()
                    .eq(TaskAssignment::getTaskId, t.getId())
                    .orderByDesc(TaskAssignment::getCreatedAt)
                    .last("LIMIT 1")
                    .one();
            if (assign != null) {
                m.put("assignType", assign.getAssignType());
                m.put("assignmentStatus", assign.getStatus());
                m.put("rejectReason", assign.getRejectReason());
                VolunteerInfo v = volunteerInfoService.getById(assign.getVolunteerId());
                if (v != null) {
                    SysUser vu = sysUserService.getById(v.getUserId());
                    m.put("volunteerName", vu != null ? vu.getRealName() : v.getRealName());
                    m.put("paymentQrcode", v.getPaymentQrcode());
                    m.put("paymentQrcodeType", v.getPaymentQrcodeType());
                } else {
                    m.put("volunteerName", "");
                    m.put("paymentQrcode", null);
                    m.put("paymentQrcodeType", null);
                }
            } else {
                m.put("assignType", "");
                m.put("assignmentStatus", "");
                m.put("rejectReason", "");
                m.put("volunteerName", "");
            }
            return m;
        }).collect(java.util.stream.Collectors.toList());

        return PageResult.success(records, taskPage.getTotal(), page, pageSize);
    }

    /**
     * 创建任务
     */
    @PostMapping
    public Result<ServiceTask> createWelfareTask(@RequestBody ServiceTask task) {
        UserPrincipal user = getCurrentUser();
        Long communityId = getCurrentCommunityId();
        if (communityId == null) {
            return Result.error("未找到社区管理员");
        }
        task.setCommunityId(communityId);
        if (task.getTaskType() == null || task.getTaskType().isBlank()) {
            task.setTaskType("PUBLIC_WELFARE");
        }
        if ("PAID".equals(task.getTaskType())
                && (task.getFee() == null || task.getFee().compareTo(java.math.BigDecimal.ZERO) <= 0)) {
            return Result.error("有偿任务金额必须大于0");
        }
        task.setPublisherId(user.getUserId());
        task.setRequesterId(user.getUserId());
        task.setRequesterType("COMMUNITY");
        // 校验时间
        if (task.getRequiredStart() != null && task.getRequiredStart().isBefore(LocalDateTime.now())) {
            return Result.error("开始时间不能早于当前时间");
        }
        if (task.getRequiredStart() != null && task.getRequiredEnd() != null
                && !task.getRequiredEnd().isAfter(task.getRequiredStart())) {
            return Result.error("结束时间必须大于开始时间");
        }
        task.setTaskSource("PUBLIC");
        task.setStatus("PENDING");
        task.setAuditStatus("PASS");
        task.setCreatedAt(LocalDateTime.now());
        if (task.getPublishedAt() == null) {
            task.setPublishedAt(LocalDateTime.now());
        }
        serviceTaskService.save(task);
        return Result.success("公益任务创建成功", task);
    }

    /**
     * 志愿者指派任务
     */
    @PutMapping("/{id}")
    public Result<Void> updateTask(@PathVariable Long id, @RequestBody ServiceTask task) {
        ServiceTask existing = serviceTaskService.getById(id);
        if (existing == null) return Result.error("任务不存在");
        if (!"PENDING".equals(existing.getStatus())) return Result.error("任务已开始，无法编辑");

        task.setId(id);
        task.setCommunityId(existing.getCommunityId());
        task.setStatus(existing.getStatus());
        task.setUpdatedAt(LocalDateTime.now());
        serviceTaskService.updateById(task);
        return Result.success("任务已更新");
    }

    @PostMapping("/{id}/assign")
    public Result<TaskAssignment> assignTask(@PathVariable Long id,
                                             @RequestParam Long volunteerId) {
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) return Result.error("任务不存在");
        if (!"PENDING".equals(task.getStatus())) return Result.error("任务已被接单，无法分配");

        VolunteerInfo volunteer = volunteerInfoService.getById(volunteerId);
        if (volunteer == null) return Result.error("志愿者不存在");

        // 检查是否已有人接单
        long existCount = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getTaskId, id).count();
        if (existCount > 0) return Result.error("该任务已被接单");

        TaskAssignment assignment = new TaskAssignment();
        assignment.setTaskId(id);
        assignment.setVolunteerId(volunteerId);
        assignment.setAssignType("ADMIN");
        assignment.setStatus("ASSIGNED");
        assignment.setCreatedAt(LocalDateTime.now());
        taskAssignmentService.save(assignment);

        task.setStatus("ASSIGNED");
        task.setTaskSource("ASSIGNED");
        task.setUpdatedAt(LocalDateTime.now());
        serviceTaskService.updateById(task);

        return Result.success("任务分配成功", assignment);
    }

    /**
     * 查看任务审核完成情况
     */
    @PutMapping("/{id}/review")
    public Result<Void> reviewTask(@PathVariable Long id,
                                    @RequestParam String action,
                                    @RequestParam(required = false) String remark) {
        UserPrincipal user = getCurrentUser();
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) {
            return Result.error("Task not found");
        }

        if ("APPROVE".equalsIgnoreCase(action)) {
            task.setStatus("COMPLETED");
        } else if ("REJECT".equalsIgnoreCase(action)) {
            task.setStatus("REJECTED");
        } else {
            return Result.error("Invalid action, use APPROVE or REJECT");
        }
        task.setUpdatedAt(LocalDateTime.now());
        serviceTaskService.updateById(task);

        // 更新指派状态
        LambdaQueryWrapper<TaskAssignment> assignWrapper = new LambdaQueryWrapper<TaskAssignment>()
                .eq(TaskAssignment::getTaskId, id)
                .eq(TaskAssignment::getStatus, "COMPLETED");
        TaskAssignment assignment = taskAssignmentService.getOne(assignWrapper);
        if (assignment != null) {
            assignment.setStatus("APPROVED".equalsIgnoreCase(action) ? "APPROVED" : "REJECTED");
            assignment.setUpdatedAt(LocalDateTime.now());
            taskAssignmentService.updateById(assignment);
        }

        return Result.success("任务审核完成");
    }

    /**
     * 获取任务统计
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getTaskStatistics() {
        Long communityId = getCurrentCommunityId();

        LambdaQueryWrapper<ServiceTask> allWrapper = new LambdaQueryWrapper<ServiceTask>();
        if (communityId != null) {
            allWrapper.eq(ServiceTask::getCommunityId, communityId);
        }
        long totalCount = serviceTaskService.count(allWrapper);

        LambdaQueryWrapper<ServiceTask> pendingWrapper = new LambdaQueryWrapper<ServiceTask>()
                .eq(ServiceTask::getStatus, "PENDING");
        if (communityId != null) {
            pendingWrapper.eq(ServiceTask::getCommunityId, communityId);
        }
        long pendingCount = serviceTaskService.count(pendingWrapper);

        LambdaQueryWrapper<ServiceTask> inProgressWrapper = new LambdaQueryWrapper<ServiceTask>()
                .and(w -> w.eq(ServiceTask::getStatus, "IN_PROGRESS")
                        .or().eq(ServiceTask::getStatus, "ASSIGNED"));
        if (communityId != null) {
            inProgressWrapper.eq(ServiceTask::getCommunityId, communityId);
        }
        long inProgressCount = serviceTaskService.count(inProgressWrapper);

        LambdaQueryWrapper<ServiceTask> completedWrapper = new LambdaQueryWrapper<ServiceTask>()
                .eq(ServiceTask::getStatus, "COMPLETED");
        if (communityId != null) {
            completedWrapper.eq(ServiceTask::getCommunityId, communityId);
        }
        long completedCount = serviceTaskService.count(completedWrapper);

        return Result.success(Map.of(
                "totalCount", totalCount,
                "pendingCount", pendingCount,
                "inProgressCount", inProgressCount,
                "completedCount", completedCount
        ));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTask(@PathVariable Long id) {
        return cancelTask(id, null);
    }

    /**
     * 取消任务 — 仅 PENDING 状态且未被接单时可取消
     */
    @PostMapping("/{id}/cancel")
    public Result<Void> cancelTask(@PathVariable Long id,
                                   @RequestParam(required = false) String reason) {
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) return Result.error("任务不存在");
        if (!"PENDING".equals(task.getStatus())) return Result.error("任务已被接单或已完成，无法取消");

        long assignCount = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getTaskId, id).count();
        if (assignCount > 0) return Result.error("该任务已被志愿者接单，无法取消");

        task.setStatus("CANCELLED");
        task.setCancelReason(reason);
        task.setUpdatedAt(LocalDateTime.now());
        serviceTaskService.updateById(task);
        return Result.success("任务已取消");
    }

    /**
     * 社区确认志愿者已完成任务：WAIT_CONFIRM -> WAIT_PAY（有偿任务）
     */
    @PostMapping("/{id}/confirm-complete")
    public Result<Void> confirmComplete(@PathVariable Long id) {
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) return Result.error("任务不存在");
        if (!"WAIT_CONFIRM".equals(task.getStatus())) return Result.error("当前状态不可确认完成");
        serviceTaskService.confirmComplete(id);
        return Result.success("已确认完成");
    }

    /**
     * 社区扫码付款：WAIT_PAY -> WAIT_SETTLE
     */
    @PostMapping("/{id}/mark-paid")
    public Result<Void> markPaid(@PathVariable Long id) {
        UserPrincipal user = getCurrentUser();
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) return Result.error("任务不存在");
        if (!"WAIT_PAY".equals(task.getStatus())) return Result.error("当前状态不可标记付款");
        serviceTaskService.markPaid(id, user.getUserId());
        return Result.success("已标记付款");
    }

}
