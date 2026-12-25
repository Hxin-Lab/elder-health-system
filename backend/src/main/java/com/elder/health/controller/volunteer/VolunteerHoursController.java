package com.elder.health.controller.volunteer;

import com.elder.health.common.result.Result;
import com.elder.health.common.result.RecordPage;
import com.elder.health.common.enums.ServiceTypes;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/volunteer/hours")
@RequiredArgsConstructor
public class VolunteerHoursController {

    private final VolunteerInfoService volunteerInfoService;
    private final TaskServiceRecordService taskServiceRecordService;
    private final TaskAssignmentService taskAssignmentService;
    private final ServiceTaskService serviceTaskService;
    private final SysUserService sysUserService;
    private final ElderInfoService elderInfoService;
    private final ServiceEvaluationService serviceEvaluationService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /**
     * 我的服务统计 + 时长记录
     */
    @GetMapping("/my-hours")
    public Result<?> getMyHours(@RequestParam(required = false) String type,
                                @RequestParam(defaultValue = "1") int page,
                                @RequestParam(defaultValue = "10") int pageSize,
                                @RequestParam(required = false) String month,
                                @RequestParam(required = false) String serviceType) {
        UserPrincipal user = getCurrentUser();
        VolunteerInfo volunteer = volunteerInfoService.findByUserId(user.getUserId());
        if (volunteer == null) return Result.error("志愿者信息未找到");

        // 所有已完成的指派记录
        List<TaskAssignment> assignments = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getVolunteerId, volunteer.getId())
                .eq(TaskAssignment::getStatus, "COMPLETED")
                .list();

        if ("summary".equals(type)) {
            int totalTasks = assignments.size();
            int totalHours = 0;
            double totalRating = 0;
            int ratedCount = 0;
            for (TaskAssignment a : assignments) {
                TaskServiceRecord sr = taskServiceRecordService.lambdaQuery()
                        .eq(TaskServiceRecord::getAssignmentId, a.getId())
                        .orderByDesc(TaskServiceRecord::getCreatedAt)
                        .last("LIMIT 1").one();
                if (sr != null && sr.getServiceDuration() != null) {
                    totalHours += sr.getServiceDuration();
                }
            }
            // 评分从 volunteer_info 取
            if (volunteer.getRating() != null) {
                totalRating = volunteer.getRating().doubleValue();
                ratedCount = volunteer.getTotalTasks() != null && volunteer.getTotalTasks() > 0 ? 1 : 0;
            }
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("totalHours", Math.round(totalHours / 60.0 * 10) / 10.0); // 分钟转小时
            summary.put("totalTasks", totalTasks);
            summary.put("rating", ratedCount > 0 ? totalRating : "--");
            return Result.success(summary);
        }

        // 时长记录列表
        List<Map<String, Object>> allRecords = new ArrayList<>();
        for (TaskAssignment a : assignments) {
            ServiceTask task = serviceTaskService.getById(a.getTaskId());
            if (task == null) continue;
            TaskServiceRecord sr = taskServiceRecordService.lambdaQuery()
                    .eq(TaskServiceRecord::getAssignmentId, a.getId())
                    .orderByDesc(TaskServiceRecord::getCreatedAt)
                    .last("LIMIT 1").one();

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("taskId", task.getId());
            m.put("title", task.getTitle());
            m.put("serviceType", task.getServiceType());
            m.put("serviceDate", sr != null ? sr.getCheckoutTime() : null);
            m.put("duration", sr != null && sr.getServiceDuration() != null
                    ? Math.round(sr.getServiceDuration() / 60.0 * 10) / 10.0 : 0);
            m.put("status", "COMPLETED");
            m.put("createdAt", a.getCreatedAt());

            // 评价
            ServiceEvaluation eval = serviceEvaluationService.lambdaQuery()
                    .eq(ServiceEvaluation::getTaskId, a.getTaskId())
                    .orderByDesc(ServiceEvaluation::getCreatedAt)
                    .last("LIMIT 1").one();
            m.put("rating", eval != null ? eval.getRating() : null);

            // 长者姓名
            ElderInfo elder = elderInfoService.getById(task.getElderId());
            if (elder != null) {
                SysUser eu = sysUserService.getById(elder.getUserId());
                m.put("elderName", eu != null ? eu.getRealName() : "");
            } else {
                m.put("elderName", "");
            }

            // 按月/服务类型过滤
            if (month != null && !month.isBlank()) {
                String recordMonth = sr != null && sr.getCheckoutTime() != null
                        ? sr.getCheckoutTime().toString().substring(0, 7) : "";
                if (!month.equals(recordMonth)) continue;
            }
            if (serviceType != null && !serviceType.isBlank()) {
                String st = task.getServiceType();
                if (!ServiceTypes.normalize(serviceType).equals(ServiceTypes.normalize(st))) continue;
            }
            allRecords.add(m);
        }

        // 按服务时间倒序
        allRecords.sort((a, b) -> {
            Object ta = a.get("serviceDate"), tb = b.get("serviceDate");
            if (ta == null) return 1; if (tb == null) return -1;
            return tb.toString().compareTo(ta.toString());
        });

        return Result.success(RecordPage.from(allRecords, page, pageSize));
    }

    /**
     * 时长排名
     */
    @GetMapping("/ranking")
    public Result<Map<String, Object>> getRanking(
            @RequestParam(required = false) String month) {
        UserPrincipal user = getCurrentUser();
        VolunteerInfo myInfo = volunteerInfoService.findByUserId(user.getUserId());

        // 按志愿者聚合服务总时长(分钟)
        List<TaskAssignment> allCompleted = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getStatus, "COMPLETED")
                .list();
        Map<Long, Integer> hoursMap = new LinkedHashMap<>();
        for (TaskAssignment a : allCompleted) {
            TaskServiceRecord sr = taskServiceRecordService.lambdaQuery()
                    .eq(TaskServiceRecord::getAssignmentId, a.getId())
                    .orderByDesc(TaskServiceRecord::getCreatedAt)
                    .last("LIMIT 1").one();
            if (sr == null) continue;
            // 按月过滤
            if (month != null && !month.isBlank()) {
                String recordMonth = sr.getCheckoutTime() != null
                        ? sr.getCheckoutTime().toString().substring(0, 7) : "";
                if (!month.equals(recordMonth)) continue;
            }
            int mins = sr.getServiceDuration() != null ? sr.getServiceDuration() : 0;
            if (mins > 0) hoursMap.merge(a.getVolunteerId(), mins, Integer::sum);
        }

        List<Map<String, Object>> ranking = new ArrayList<>();
        int myRank = 0;
        int rank = 1;
        for (Map.Entry<Long, Integer> e : hoursMap.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .collect(Collectors.toList())) {
            VolunteerInfo vi = volunteerInfoService.getById(e.getKey());
            if (vi == null) continue;
            SysUser vu = sysUserService.getById(vi.getUserId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("volunteerId", vi.getId());
            m.put("volunteerName", vu != null ? vu.getRealName() : "");
            m.put("totalHours", Math.round(e.getValue() / 60.0 * 10) / 10.0);
            m.put("totalTasks", 0);
            m.put("rating", vi.getRating() != null ? vi.getRating() : 0);
            m.put("isMe", myInfo != null && vi.getId().equals(myInfo.getId()));
            ranking.add(m);
            if (myInfo != null && vi.getId().equals(myInfo.getId())) {
                myRank = rank;
            }
            rank++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("records", ranking);
        if (myInfo != null && myRank > 0) {
            Map<String, Object> mr = new LinkedHashMap<>();
            mr.put("rank", myRank);
            mr.put("totalHours", myInfo.getTotalHours());
            mr.put("totalTasks", myInfo.getTotalTasks());
            mr.put("rating", myInfo.getRating());
            result.put("myRank", mr);
        }
        return Result.success(result);
    }
}
