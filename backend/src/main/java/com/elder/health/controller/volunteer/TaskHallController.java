package com.elder.health.controller.volunteer;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.elder.health.common.result.Result;
import com.elder.health.common.result.RecordPage;
import com.elder.health.common.exception.BusinessException;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/volunteer/task-hall")
@RequiredArgsConstructor
public class TaskHallController {

    private final ServiceTaskService serviceTaskService;
    private final TaskAssignmentService taskAssignmentService;
    private final VolunteerInfoService volunteerInfoService;
    private final ChatMessageService chatMessageService;
    private final ElderInfoService elderInfoService;
    private final SysUserService sysUserService;
    private final TaskServiceRecordService taskServiceRecordService;
    private final ServiceEvaluationService serviceEvaluationService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /**
     * 获取所有可用任务信息 — type=PUBLIC 公益任务池 / type=DIRECT 定向指派给本人的任务
     */
    @GetMapping("/list")
    public Result<RecordPage<ServiceTask>> listAvailableTasks(
            @RequestParam(defaultValue = "PUBLIC") String type,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int pageSize) {
        UserPrincipal user = getCurrentUser();
        VolunteerInfo volunteer = volunteerInfoService.findByUserId(user.getUserId());
        if (volunteer == null) {
            return Result.error("志愿者信息未找到");
        }
        Long communityId = volunteer.getCommunityId();
        if (communityId == null) {
            SysUser sysUser = sysUserService.getById(user.getUserId());
            communityId = sysUser != null ? sysUser.getCommunityId() : null;
        }
        if (communityId == null) {
            return Result.error("未绑定社区");
        }

        if ("DIRECT".equalsIgnoreCase(type)) {
            // 定向指派：只显示管理员指派给本人且尚未确认的任务
            List<TaskAssignment> assignments = taskAssignmentService.lambdaQuery()
                    .eq(TaskAssignment::getVolunteerId, volunteer.getId())
                    .eq(TaskAssignment::getAssignType, "ADMIN")
                    .eq(TaskAssignment::getStatus, "ASSIGNED")
                    .orderByDesc(TaskAssignment::getCreatedAt)
                    .list();
            if (assignments.isEmpty()) return Result.success(RecordPage.from(List.of(), page, pageSize));
            List<Long> taskIds = assignments.stream()
                    .map(TaskAssignment::getTaskId).collect(Collectors.toList());
            List<ServiceTask> tasks = serviceTaskService.lambdaQuery()
                    .in(ServiceTask::getId, taskIds)
                    .eq(ServiceTask::getCommunityId, communityId)
                    .orderByDesc(ServiceTask::getCreatedAt)
                    .list();
            return Result.success(RecordPage.from(tasks, page, pageSize));
        }

        // 任务大厅：公开发布 + 本社区 + 待接单，公益与有偿任务都展示（排除已指派的）
        LambdaQueryWrapper<ServiceTask> wrapper = new LambdaQueryWrapper<ServiceTask>()
                .eq(ServiceTask::getCommunityId, communityId)
                .in(ServiceTask::getTaskType, "PUBLIC_WELFARE", "PAID")
                .eq(ServiceTask::getStatus, "PENDING")
                .eq(ServiceTask::getTaskSource, "PUBLIC")
                .orderByDesc(ServiceTask::getCreatedAt);
        List<ServiceTask> tasks = serviceTaskService.list(wrapper);
        return Result.success(RecordPage.from(tasks, page, pageSize));
    }

    /**
     * 抓取任务
     */
    @PostMapping("/{taskId}/grab")
    public Result<TaskAssignment> grabTask(@PathVariable Long taskId) {
        UserPrincipal user = getCurrentUser();

        ServiceTask task = serviceTaskService.getById(taskId);
        if (task == null) {
            return Result.error("任务未找到");
        }
        if (!"PENDING".equals(task.getStatus())) {
            return Result.error("没有可用的任务");
        }

        VolunteerInfo volunteer = volunteerInfoService.findByUserId(user.getUserId());
        if (volunteer == null) {
            return Result.error("志愿者资料未找到");
        }

        TaskAssignment assignment = new TaskAssignment();
        assignment.setTaskId(taskId);
        assignment.setVolunteerId(volunteer.getId());
        assignment.setAssignType("VOLUNTEER");
        assignment.setStatus("IN_PROGRESS");
        assignment.setCreatedAt(LocalDateTime.now());
        taskAssignmentService.save(assignment);

        task.setStatus("IN_PROGRESS");
        serviceTaskService.updateById(task);

        // 自动发消息给长者，建立联系人关系
        try {
            ElderInfo elder = elderInfoService.getById(task.getElderId());
            if (elder != null) {
                SysUser volunteerUser = sysUserService.getById(volunteer.getUserId());
                String volunteerName = volunteerUser != null ? volunteerUser.getRealName() : "志愿者";
                ChatMessage msg = new ChatMessage();
                msg.setSenderId(user.getUserId());
                msg.setReceiverId(elder.getUserId());
                msg.setContent("您好，我是志愿者" + volunteerName + "，已接取您的任务「" + task.getTitle() + "」，我会尽快为您服务。");
                msg.setMsgType("TEXT");
                msg.setIsRead(0);
                msg.setCreatedAt(LocalDateTime.now());
                chatMessageService.save(msg);
            }
        } catch (Exception e) {
            // 发消息失败不影响抢单
            log.warn("发送通知长者信息失败", e);
        }

        return Result.success("抢单成功", assignment);
    }

    /**
     * 接受指派任务
     */
    @PostMapping("/{taskId}/accept")
    public Result<Void> acceptTask(@PathVariable Long taskId) {
        UserPrincipal user = getCurrentUser();
        VolunteerInfo volunteer = volunteerInfoService.findByUserId(user.getUserId());
        if (volunteer == null) return Result.error("志愿者信息未找到");

        TaskAssignment assignment = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getTaskId, taskId)
                .eq(TaskAssignment::getVolunteerId, volunteer.getId())
                .eq(TaskAssignment::getAssignType, "ADMIN")
                .eq(TaskAssignment::getStatus, "ASSIGNED")
                .one();
        if (assignment == null) return Result.error("指派记录不存在或已处理");

        ServiceTask task = serviceTaskService.getById(taskId);
        if (task == null) return Result.error("任务不存在");

        assignment.setStatus("IN_PROGRESS");
        assignment.setAcceptedAt(LocalDateTime.now());
        taskAssignmentService.updateById(assignment);

        task.setStatus("IN_PROGRESS");
        task.setUpdatedAt(LocalDateTime.now());
        serviceTaskService.updateById(task);

        return Result.success("已接受任务");
    }

    /**
     * 拒绝指派任务 — 任务回到待接单状态，其他志愿者可抢
     */
    @PostMapping("/{taskId}/reject")
    public Result<Void> rejectTask(@PathVariable Long taskId,
                                   @RequestParam(required = false) String reason) {
        UserPrincipal user = getCurrentUser();
        VolunteerInfo volunteer = volunteerInfoService.findByUserId(user.getUserId());
        if (volunteer == null) return Result.error("志愿者信息未找到");

        TaskAssignment assignment = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getTaskId, taskId)
                .eq(TaskAssignment::getVolunteerId, volunteer.getId())
                .eq(TaskAssignment::getAssignType, "ADMIN")
                .eq(TaskAssignment::getStatus, "ASSIGNED")
                .one();
        if (assignment == null) return Result.error("指派记录不存在或已处理");

        ServiceTask task = serviceTaskService.getById(taskId);
        if (task == null) return Result.error("任务不存在");

        // 记录拒绝原因，任务回到待接单
        assignment.setStatus("REJECTED");
        assignment.setRejectReason(reason);
        assignment.setRejectedAt(LocalDateTime.now());
        taskAssignmentService.updateById(assignment);

        task.setStatus("PENDING");
        task.setTaskSource("PUBLIC");
        task.setUpdatedAt(LocalDateTime.now());
        serviceTaskService.updateById(task);

        return Result.success("已拒绝，任务回到任务大厅");
    }

    /** 签到前退出接单；保留长者需求并重新开放任务大厅。 */
    @PostMapping("/{taskId}/cancel")
    @Transactional
    public Result<Void> cancelTask(@PathVariable Long taskId) {
        VolunteerInfo volunteer = volunteerInfoService.findByUserId(getCurrentUser().getUserId());
        if (volunteer == null) return Result.forbidden("志愿者资料不存在");
        TaskAssignment assignment = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getTaskId, taskId)
                .eq(TaskAssignment::getVolunteerId, volunteer.getId())
                .eq(TaskAssignment::getStatus, "IN_PROGRESS").last("FOR UPDATE").one();
        if (assignment == null) return Result.error(409, "没有可退出的本人接单记录");
        ServiceTask task = serviceTaskService.lambdaQuery()
                .eq(ServiceTask::getId, taskId).last("FOR UPDATE").one();
        if (task == null || !"IN_PROGRESS".equals(task.getStatus())) return Result.error(409, "任务状态已变更");
        TaskServiceRecord record = taskServiceRecordService.lambdaQuery()
                .eq(TaskServiceRecord::getAssignmentId, assignment.getId()).one();
        if (record != null && record.getCheckinTime() != null) return Result.error(409, "已签到任务不能直接退出，请联系社区处理");
        assignment.setStatus("CANCELLED");
        assignment.setRejectReason("志愿者在签到前退出接单");
        assignment.setUpdatedAt(LocalDateTime.now());
        task.setStatus("PENDING");
        task.setTaskSource("PUBLIC");
        task.setUpdatedAt(LocalDateTime.now());
        if (!taskAssignmentService.updateById(assignment) || !serviceTaskService.updateById(task)) {
            throw new BusinessException("退出接单失败，请重试");
        }
        return Result.success("已退出，任务已返回大厅");
    }

    /**
     * 获取我的任务
     */
    @GetMapping("/my-tasks")
    public Result<RecordPage<Map<String, Object>>> listMyTasks(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int pageSize,
            @RequestParam(required = false) String phase) {
        UserPrincipal user = getCurrentUser();
        VolunteerInfo volunteer = volunteerInfoService.findByUserId(user.getUserId());
        if (volunteer == null) {
            return Result.error("志愿者信息未找到");
        }

        LambdaQueryWrapper<TaskAssignment> wrapper = new LambdaQueryWrapper<TaskAssignment>()
                .in(TaskAssignment::getAssignType, "VOLUNTEER", "ADMIN")
                .eq(TaskAssignment::getVolunteerId, volunteer.getId());
        if (phase != null && !"SETTLEMENT".equals(phase)) {
            return Result.error(400, "无效的任务阶段");
        }
        if ("SETTLEMENT".equals(phase)) {
            wrapper.in(TaskAssignment::getStatus, "WAIT_CONFIRM", "WAIT_PAY", "WAIT_SETTLE");
        } else if (status != null && !status.isBlank()) {
            if ("WAIT_GROUP".equals(status)) { // 兼容旧客户端的分组参数，不是任务状态。
                wrapper.in(TaskAssignment::getStatus, "WAIT_CONFIRM", "WAIT_PAY", "WAIT_SETTLE");
            } else {
                wrapper.eq(TaskAssignment::getStatus, status);
            }
        }
        wrapper.orderByDesc(TaskAssignment::getCreatedAt);
        List<TaskAssignment> assignments = taskAssignmentService.list(wrapper);

        // 封装任务数据
        List<Map<String, Object>> result = assignments.stream().map(a -> {
            ServiceTask task = serviceTaskService.getById(a.getTaskId());
            Map<String, Object> m = new LinkedHashMap<>();
            if (task != null) {
                m.put("id", task.getId());
                m.put("taskId", task.getId());
                m.put("title", task.getTitle());
                m.put("serviceType", task.getServiceType());
                m.put("description", task.getDescription());
                m.put("status", task.getStatus());
                m.put("location", task.getLocation());
                m.put("requiredStart", task.getRequiredStart());
                m.put("estimatedHours", task.getEstimatedHours());
                m.put("actualHours", task.getActualHours());
                m.put("taskType", task.getTaskType());
                m.put("fee", task.getFee());
                m.put("paidAt", task.getPaidAt());
                m.put("settledAt", task.getSettledAt());
                m.put("payerId", task.getPayerId());
                m.put("elderId", task.getElderId());
                m.put("volunteerNum", task.getVolunteerNum());
                m.put("createdAt", task.getCreatedAt());
            }
            m.put("assignmentId", a.getId());
            m.put("assignType", a.getAssignType());
            m.put("assignmentStatus", a.getStatus());
            m.put("actualStartTime", a.getAcceptedAt());

            // 服务记录
            TaskServiceRecord sr = taskServiceRecordService.lambdaQuery()
                    .eq(TaskServiceRecord::getAssignmentId, a.getId())
                    .orderByDesc(TaskServiceRecord::getCreatedAt)
                    .last("LIMIT 1").one();
            m.put("hasCheckin", sr != null && sr.getCheckinTime() != null);
            m.put("checkinTime", sr != null ? sr.getCheckinTime() : null);
            m.put("checkinPhoto", sr != null ? sr.getCheckinPhoto() : null);
            m.put("hasCheckout", sr != null && sr.getCheckoutTime() != null);
            m.put("checkoutTime", sr != null ? sr.getCheckoutTime() : null);
            m.put("checkoutPhoto", sr != null ? sr.getCheckoutPhoto() : null);
            m.put("anomalyFlag", sr != null && sr.getAnomalyFlag() != null && sr.getAnomalyFlag() == 1);
            m.put("anomalyDesc", sr != null ? sr.getAnomalyDesc() : null);

            // 评价
            ServiceEvaluation eval = serviceEvaluationService.lambdaQuery()
                    .eq(ServiceEvaluation::getTaskId, a.getTaskId())
                    .orderByDesc(ServiceEvaluation::getCreatedAt)
                    .last("LIMIT 1").one();
            m.put("evalRating", eval != null ? eval.getRating() : null);
            m.put("evalContent", eval != null ? eval.getContent() : null);
            m.put("evalImages", eval != null ? eval.getImages() : null);
            return m;
        }).collect(java.util.stream.Collectors.toList());

        return Result.success(RecordPage.from(result, page, pageSize));
    }

    /**
     * 获取任务详情
     */
    @GetMapping("/my-tasks/{id}")
    public Result<Map<String, Object>> getTaskDetail(@PathVariable Long id) {
        VolunteerInfo volunteer = volunteerInfoService.findByUserId(getCurrentUser().getUserId());
        TaskAssignment assignment = taskAssignmentService.getById(id);
        if (assignment == null) return Result.error("指派任务不存在");
        if (volunteer == null || !Objects.equals(assignment.getVolunteerId(), volunteer.getId())) {
            return Result.error(403, "不能查看其他志愿者的任务");
        }
        ServiceTask task = serviceTaskService.getById(assignment.getTaskId());
        if (task == null) return Result.error("任务不存在");
        TaskServiceRecord record = taskServiceRecordService.lambdaQuery()
                .eq(TaskServiceRecord::getAssignmentId, id).orderByDesc(TaskServiceRecord::getCreatedAt)
                .last("LIMIT 1").one();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", task.getId());
        data.put("assignmentId", id);
        data.put("assignmentStatus", assignment.getStatus());
        data.put("title", task.getTitle());
        data.put("serviceType", task.getServiceType());
        data.put("taskType", task.getTaskType());
        data.put("description", task.getDescription());
        data.put("location", task.getLocation());
        data.put("requiredStart", task.getRequiredStart());
        data.put("hasCheckin", record != null && record.getCheckinTime() != null);
        data.put("hasCheckout", record != null && record.getCheckoutTime() != null);
        data.put("checkinTime", record != null ? record.getCheckinTime() : null);
        data.put("checkoutTime", record != null ? record.getCheckoutTime() : null);
        data.put("checkinPhoto", record != null ? record.getCheckinPhoto() : null);
        data.put("checkoutPhoto", record != null ? record.getCheckoutPhoto() : null);
        data.put("serviceDuration", record != null ? record.getServiceDuration() : null);
        data.put("anomalyFlag", record != null && Integer.valueOf(1).equals(record.getAnomalyFlag()));
        data.put("anomalyDesc", record != null ? record.getAnomalyDesc() : null);
        return Result.success(data);
    }

    /**
     * 志愿者确认到账：WAIT_SETTLE -> COMPLETED
     */
    @PostMapping("/{taskId}/confirm-settled")
    public Result<Void> confirmSettled(@PathVariable Long taskId) {
        UserPrincipal user = getCurrentUser();
        VolunteerInfo volunteer = volunteerInfoService.findByUserId(user.getUserId());
        if (volunteer == null) return Result.error("志愿者信息未找到");

        ServiceTask task = serviceTaskService.getById(taskId);
        if (task == null) return Result.error("任务不存在");

        long cnt = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getTaskId, taskId)
                .eq(TaskAssignment::getVolunteerId, volunteer.getId())
                .count();
        if (cnt == 0) return Result.error("无权操作该任务");
        if (!"WAIT_SETTLE".equals(task.getStatus())) return Result.error("当前状态不可确认到账");

        serviceTaskService.confirmSettled(taskId);
        return Result.success("已确认到账，任务完成");
    }
}
