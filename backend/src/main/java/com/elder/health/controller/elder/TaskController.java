package com.elder.health.controller.elder;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.ServiceEvaluation;
import com.elder.health.entity.*;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.ServiceEvaluationService;
import com.elder.health.service.ServiceTaskService;
import com.elder.health.service.SysUserService;
import com.elder.health.service.TaskAssignmentService;
import com.elder.health.service.VolunteerInfoService;
import com.elder.health.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/elder/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final ServiceTaskService serviceTaskService;
    private final ServiceEvaluationService serviceEvaluationService;
    private final ElderInfoService elderInfoService;
    private final SysUserService sysUserService;
    private final TaskAssignmentService taskAssignmentService;
    private final VolunteerInfoService volunteerInfoService;

    private ElderInfo getCurrentElder() {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        ElderInfo elder = elderInfoService.findByUserId(principal.getUserId());
        if (elder == null) {
            throw new RuntimeException("未找到老人信息");
        }
        return elder;
    }

    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue = "mine") String type,
                          @RequestParam(defaultValue = "1") long page,
                          @RequestParam(defaultValue = "10") long pageSize) {
        ElderInfo elder = getCurrentElder();
        LambdaQueryWrapper<ServiceTask> wrapper = new LambdaQueryWrapper<ServiceTask>()
                .orderByDesc(ServiceTask::getCreatedAt);
        if ("published".equals(type)) {
            wrapper.eq(ServiceTask::getPublisherId, elder.getUserId());
        } else {
            wrapper.eq(ServiceTask::getElderId, elder.getId());
        }
        if ("mine".equals(type)) {
            Page<ServiceTask> taskPage = serviceTaskService.page(new Page<>(page, pageSize), wrapper);
            List<ServiceTask> list = taskPage.getRecords();
            List<Map<String, Object>> result = enrichTasks(list);
            return PageResult.success(result, taskPage.getTotal(), page, pageSize);
        }
        List<ServiceTask> list = serviceTaskService.list(wrapper);
        List<Map<String, Object>> result = enrichTasks(list);
        return Result.success(result);
    }

    private List<Map<String, Object>> enrichTasks(List<ServiceTask> list) {
        return list.stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("title", t.getTitle());
            m.put("serviceType", t.getServiceType());
            m.put("description", t.getDescription());
            m.put("status", t.getStatus());
            m.put("location", t.getLocation());
            m.put("requiredStart", t.getRequiredStart());
            m.put("estimatedHours", t.getEstimatedHours());
            m.put("volunteerNum", t.getVolunteerNum());
            m.put("emergencyLevel", t.getEmergencyLevel());
            m.put("createdAt", t.getCreatedAt());
            m.put("taskType", t.getTaskType());
            m.put("fee", t.getFee());
            m.put("paidAt", t.getPaidAt());
            m.put("settledAt", t.getSettledAt());
            m.put("payerId", t.getPayerId());
            TaskAssignment assign = taskAssignmentService.lambdaQuery()
                    .eq(TaskAssignment::getTaskId, t.getId())
                    .orderByDesc(TaskAssignment::getCreatedAt)
                    .last("LIMIT 1").one();
            if (assign != null) {
                VolunteerInfo vi = volunteerInfoService.getById(assign.getVolunteerId());
                if (vi != null) {
                    SysUser vu = sysUserService.getById(vi.getUserId());
                    m.put("volunteerName", vu != null ? vu.getRealName() : "");
                    m.put("volunteerPhone", vu != null ? vu.getPhone() : "");
                    m.put("paymentQrcode", vi.getPaymentQrcode());
                    m.put("paymentQrcodeType", vi.getPaymentQrcodeType());
                }
            }
            ServiceEvaluation eval = serviceEvaluationService.lambdaQuery()
                    .eq(ServiceEvaluation::getTaskId, t.getId())
                    .orderByDesc(ServiceEvaluation::getCreatedAt)
                    .last("LIMIT 1").one();
            m.put("evalRating", eval != null ? eval.getRating() : null);
            m.put("evalContent", eval != null ? eval.getContent() : null);
            m.put("evalImages", eval != null ? eval.getImages() : null);
            return m;
        }).collect(Collectors.toList());
    }

    @PostMapping
    public Result<Void> create(@RequestBody ServiceTask task) {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        ElderInfo elder = getCurrentElder();
        SysUser user = sysUserService.getById(principal.getUserId());
        task.setElderId(elder.getId());
        task.setPublisherId(principal.getUserId());
        task.setRequesterId(principal.getUserId());
        task.setRequesterType("ELDER");
        task.setCommunityId(user != null ? user.getCommunityId() : null);
        if (task.getTaskType() == null || task.getTaskType().isBlank()) {
            task.setTaskType("PUBLIC_WELFARE");
        }
        // 公益任务不需要金额和支付
        if(task.getTaskType() != null && task.getTaskType().equals("PUBLIC_WELFARE")){
            task.setFee(null);
            task.setPaymentMethod(null);
        }
        // 有偿任务金额必须大于0
        if("PAID".equals(task.getTaskType())
                && (task.getFee() == null || task.getFee().compareTo(java.math.BigDecimal.ZERO) <= 0)){
            return Result.error("有偿任务金额必须大于0");
        }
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
        return Result.success();
    }

    /**
     * 取消任务 — 仅 PENDING 状态且未被接单时可取消
     */
    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id,
                               @RequestParam(required = false) String reason) {
        ElderInfo elder = getCurrentElder();
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) return Result.error("任务不存在");
        if (!task.getElderId().equals(elder.getId())) return Result.error("无权操作该任务");
        if (!"PENDING".equals(task.getStatus())) return Result.error("任务已被接单或已完成，无法取消");

        task.setStatus("CANCELLED");
        task.setCancelReason(reason);
        task.setUpdatedAt(LocalDateTime.now());
        serviceTaskService.updateById(task);
        return Result.success("任务已取消");
    }

    @GetMapping("/{id}")
    public Result<ServiceTask> detail(@PathVariable Long id) {
        ElderInfo elder = getCurrentElder();
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) {
            return Result.error("任务不存在");
        }
        if (!task.getElderId().equals(elder.getId())) {
            return Result.error("无权查看该任务");
        }
        return Result.success(task);
    }

    @PutMapping("/{id}/confirm")
    public Result<Void> confirm(@PathVariable Long id) {
        ElderInfo elder = getCurrentElder();
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) {
            return Result.error("任务不存在");
        }
        if (!task.getElderId().equals(elder.getId())) {
            return Result.error("无权操作该任务");
        }
        serviceTaskService.completeTask(id, null);
        return Result.success();
    }

    @PostMapping("/{taskId}/evaluate")
    public Result<Void> evaluate(@PathVariable Long taskId, @RequestBody ServiceEvaluation evaluation) {
        ElderInfo elder = getCurrentElder();

        ServiceTask task = serviceTaskService.getById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }
        if (!task.getElderId().equals(elder.getId())) {
            return Result.error("无权评价该任务");
        }

        evaluation.setTaskId(taskId);
        evaluation.setElderId(elder.getId());
        UserPrincipal p = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        evaluation.setEvaluatorId(p.getUserId());
        evaluation.setEvaluatorType("ELDER");
        TaskAssignment assign = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getTaskId, taskId)
                .orderByDesc(TaskAssignment::getCreatedAt)
                .last("LIMIT 1").one();
        if (assign != null) evaluation.setAssignmentId(assign.getId());
        if (evaluation.getIsAnonymous() == null) evaluation.setIsAnonymous(0);
        evaluation.setCreatedAt(LocalDateTime.now());
        serviceEvaluationService.save(evaluation);

        // 重新计算志愿者评分
        if (assign != null && assign.getVolunteerId() != null) {
            List<TaskAssignment> allAssigns = taskAssignmentService.lambdaQuery()
                    .eq(TaskAssignment::getVolunteerId, assign.getVolunteerId())
                    .list();
            if (!allAssigns.isEmpty()) {
                List<Long> assignIds = allAssigns.stream().map(TaskAssignment::getId).collect(Collectors.toList());
                List<ServiceEvaluation> allEvals = serviceEvaluationService.lambdaQuery()
                        .in(ServiceEvaluation::getAssignmentId, assignIds)
                        .list();
                if (!allEvals.isEmpty()) {
                    int sum = allEvals.stream().mapToInt(ServiceEvaluation::getRating).sum();
                    double score = (double) sum / (allEvals.size() * 5);
                    VolunteerInfo vi = volunteerInfoService.getById(assign.getVolunteerId());
                    if (vi != null) {
                        vi.setRating(java.math.BigDecimal.valueOf(Math.round(score * 100) / 100.0));
                        volunteerInfoService.updateById(vi);
                    }
                }
            }
        }
        return Result.success();
    }

    /**
     * 长者确认志愿者已完成任务：WAIT_CONFIRM -> WAIT_PAY
     */
    @PostMapping("/{id}/confirm-complete")
    public Result<Void> confirmComplete(@PathVariable Long id) {
        ElderInfo elder = getCurrentElder();
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) return Result.error("任务不存在");
        if (!elder.getId().equals(task.getElderId())) return Result.error("无权操作该任务");
        if (!"WAIT_CONFIRM".equals(task.getStatus())) return Result.error("当前状态不可确认完成");
        serviceTaskService.confirmComplete(id);
        return Result.success("已确认完成");
    }

    /**
     * 长者扫码付款：WAIT_PAY -> WAIT_SETTLE
     */
    @PostMapping("/{id}/mark-paid")
    public Result<Void> markPaid(@PathVariable Long id) {
        ElderInfo elder = getCurrentElder();
        UserPrincipal p = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) return Result.error("任务不存在");
        if (!elder.getId().equals(task.getElderId())) return Result.error("无权操作该任务");
        if (!"WAIT_PAY".equals(task.getStatus())) return Result.error("当前状态不可标记付款");
        serviceTaskService.markPaid(id, p.getUserId());
        return Result.success("已标记付款");
    }
}
