package com.elder.health.controller.family;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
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
@RequestMapping("/api/family/tasks")
@RequiredArgsConstructor
public class FamilyTaskController {

    private final FamilyBindingService familyBindingService;
    private final ServiceTaskService serviceTaskService;
    private final SysUserService sysUserService;
    private final ElderInfoService elderInfoService;
    private final TaskAssignmentService taskAssignmentService;
    private final VolunteerInfoService volunteerInfoService;
    private final ServiceEvaluationService serviceEvaluationService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /**
     * 分页获取绑定长者的任务
     */
    @GetMapping("/list")
    public Result<?> listTasks(@RequestParam(defaultValue = "1") int page,
                               @RequestParam(defaultValue = "10") int pageSize,
                               @RequestParam(required = false) Long elderId,
                               @RequestParam(required = false) String status) {
        UserPrincipal user = getCurrentUser();
        List<FamilyBinding> bindings = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, user.getUserId())
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .list();
        List<Long> elderIds = bindings.stream().map(FamilyBinding::getElderId).collect(Collectors.toList());
        if (elderIds.isEmpty()) return PageResult.success(List.of(), 0, page, pageSize);

        LambdaQueryWrapper<ServiceTask> wrapper = new LambdaQueryWrapper<ServiceTask>()
                .in(ServiceTask::getElderId, elderIds);
        if (elderId != null) wrapper.eq(ServiceTask::getElderId, elderId);
        if (status != null && !status.isBlank()) wrapper.eq(ServiceTask::getStatus, status);
        wrapper.orderByDesc(ServiceTask::getCreatedAt);

        Page<ServiceTask> taskPage = serviceTaskService.page(new Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> result = taskPage.getRecords().stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("title", t.getTitle());
            m.put("serviceType", t.getServiceType());
            m.put("taskType", t.getTaskType());
            m.put("description", t.getDescription());
            m.put("status", t.getStatus());
            m.put("location", t.getLocation());
            m.put("requiredStart", t.getRequiredStart());
            m.put("estimatedHours", t.getEstimatedHours());
            m.put("volunteerNum", t.getVolunteerNum());
            m.put("emergencyLevel", t.getEmergencyLevel());
            m.put("createdAt", t.getCreatedAt());
            m.put("fee", t.getFee());
            m.put("paidAt", t.getPaidAt());
            m.put("settledAt", t.getSettledAt());
            m.put("payerId", t.getPayerId());
            // 长者姓名
            ElderInfo ei = elderInfoService.getById(t.getElderId());
            SysUser eu = ei != null ? sysUserService.getById(ei.getUserId()) : null;
            m.put("elderName", eu != null ? eu.getRealName() : "");
            m.put("elderAvatar", eu != null ? eu.getAvatar() : null);
            // 志愿者姓名
            TaskAssignment assign = taskAssignmentService.lambdaQuery()
                    .eq(TaskAssignment::getTaskId, t.getId())
                    .orderByDesc(TaskAssignment::getCreatedAt).last("LIMIT 1").one();
            if (assign != null) {
                VolunteerInfo vi = volunteerInfoService.getById(assign.getVolunteerId());
                if (vi != null) {
                    SysUser vu = sysUserService.getById(vi.getUserId());
                    m.put("volunteerName", vu != null ? vu.getRealName() : "");
                    m.put("paymentQrcode", vi.getPaymentQrcode());
                    m.put("paymentQrcodeType", vi.getPaymentQrcodeType());
                }
            }
            // 评价（家属）
            ServiceEvaluation eval = serviceEvaluationService.lambdaQuery()
                    .eq(ServiceEvaluation::getTaskId, t.getId())
                    .eq(ServiceEvaluation::getEvaluatorType, "FAMILY")
                    .orderByDesc(ServiceEvaluation::getCreatedAt)
                    .last("LIMIT 1").one();
            m.put("evaluated", eval != null);
            m.put("evalRating", eval != null ? eval.getRating() : null);
            m.put("evalContent", eval != null ? eval.getContent() : null);
            m.put("evalImages", eval != null ? eval.getImages() : null);
            return m;
        }).collect(Collectors.toList());

        return PageResult.success(result, taskPage.getTotal(), page, pageSize);
    }

    /**
     * 创建长者付费任务
     */
    @PostMapping
    public Result<ServiceTask> createPaidTask(@RequestBody ServiceTask task) {
        UserPrincipal user = getCurrentUser();
        if (task.getTaskType() == null || task.getTaskType().isBlank()) {
            task.setTaskType("PUBLIC_WELFARE");
        }
        if ("PAID".equals(task.getTaskType())
                && (task.getFee() == null || task.getFee().compareTo(java.math.BigDecimal.ZERO) <= 0)) {
            return Result.error("有偿任务金额必须大于0");
        }
        if (task.getRequiredStart() != null && task.getRequiredStart().isBefore(LocalDateTime.now())) {
            return Result.error("开始时间不能早于当前时间");
        }
        task.setTaskSource("PUBLIC");
        task.setStatus("PENDING");
        task.setAuditStatus("PASS");
        task.setRequesterId(user.getUserId());
        task.setRequesterType("FAMILY");
        task.setPublisherId(user.getUserId());
        task.setCreatedAt(LocalDateTime.now());
        if (task.getPublishedAt() == null) {
            task.setPublishedAt(LocalDateTime.now());
        }

        if (task.getCommunityId() == null && task.getElderId() != null) {
            ElderInfo elder = elderInfoService.getById(task.getElderId());
            if (elder != null) {
                SysUser sysUser = sysUserService.getById(elder.getUserId());
                if (sysUser != null) task.setCommunityId(sysUser.getCommunityId());
            }
        }
        serviceTaskService.save(task);
        return Result.success("任务创建成功", task);
    }

    /**
     * 获取任务详情信息
     */
    @GetMapping("/{id}")
    public Result<ServiceTask> getTaskDetail(@PathVariable Long id) {
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) {
            return Result.error("任务未找到");
        }
        return Result.success(task);
    }

    /**
     * 取消任务 — 仅 PENDING 状态且未被接单时可取消
     */
    @PostMapping("/{id}/cancel")
    public Result<Void> cancelTask(@PathVariable Long id,
                                   @RequestParam(required = false) String reason) {
        UserPrincipal user = getCurrentUser();
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) return Result.error("任务不存在");
        // 校验是本家属发的任务
        if (!user.getUserId().equals(task.getRequesterId())) return Result.error("无权操作该任务");
        if (!"PENDING".equals(task.getStatus())) return Result.error("任务已被接单或已完成，无法取消");

        task.setStatus("CANCELLED");
        task.setCancelReason(reason);
        task.setUpdatedAt(LocalDateTime.now());
        serviceTaskService.updateById(task);
        return Result.success("任务已取消");
    }

    /**
     * 家属确认志愿者已完成任务：WAIT_CONFIRM -> WAIT_PAY
     */
    @PostMapping("/{id}/confirm-complete")
    public Result<Void> confirmComplete(@PathVariable Long id) {
        UserPrincipal user = getCurrentUser();
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) return Result.error("任务不存在");
        if (!isFamilyAuthorized(task, user.getUserId())) return Result.error("无权操作该任务");
        if (!"WAIT_CONFIRM".equals(task.getStatus())) return Result.error("当前状态不可确认完成");
        serviceTaskService.confirmComplete(id);
        return Result.success("已确认完成");
    }

    /**
     * 家属扫码付款：WAIT_PAY -> WAIT_SETTLE
     */
    @PostMapping("/{id}/mark-paid")
    public Result<Void> markPaid(@PathVariable Long id) {
        UserPrincipal user = getCurrentUser();
        ServiceTask task = serviceTaskService.getById(id);
        if (task == null) return Result.error("任务不存在");
        if (!isFamilyAuthorized(task, user.getUserId())) return Result.error("无权操作该任务");
        if (!"WAIT_PAY".equals(task.getStatus())) return Result.error("当前状态不可标记付款");
        serviceTaskService.markPaid(id, user.getUserId());
        return Result.success("已标记付款");
    }

    /**
     * 家属评价服务
     */
    @PostMapping("/{taskId}/evaluate")
    public Result<Void> evaluate(@PathVariable Long taskId, @RequestBody ServiceEvaluation evaluation) {
        UserPrincipal user = getCurrentUser();
        ServiceTask task = serviceTaskService.getById(taskId);
        if (task == null) return Result.error("任务不存在");
        if (!isFamilyAuthorized(task, user.getUserId())) return Result.error("无权评价该任务");

        evaluation.setTaskId(taskId);
        evaluation.setElderId(task.getElderId());
        evaluation.setEvaluatorId(user.getUserId());
        evaluation.setEvaluatorType("FAMILY");
        TaskAssignment assign = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getTaskId, taskId)
                .orderByDesc(TaskAssignment::getCreatedAt)
                .last("LIMIT 1").one();
        if (assign != null) evaluation.setAssignmentId(assign.getId());
        if (evaluation.getIsAnonymous() == null) evaluation.setIsAnonymous(0);
        evaluation.setCreatedAt(LocalDateTime.now());
        serviceEvaluationService.save(evaluation);
        return Result.success("评价成功");
    }

    private boolean isFamilyAuthorized(ServiceTask task, Long userId) {
        if (userId.equals(task.getRequesterId())) return true;
        Long elderId = task.getElderId();
        if (elderId == null) return false;
        return familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, userId)
                .eq(FamilyBinding::getElderId, elderId)
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .count() > 0;
    }
}
