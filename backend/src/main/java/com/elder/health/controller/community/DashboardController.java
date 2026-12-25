package com.elder.health.controller.community;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.elder.health.common.result.Result;
import com.elder.health.entity.Activity;
import com.elder.health.entity.CommunityAdmin;
import com.elder.health.entity.ServiceTask;
import com.elder.health.entity.SysUser;
import com.elder.health.service.*;
import com.elder.health.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/community/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final CommunityAdminService communityAdminService;
    private final SysUserService sysUserService;
    private final ActivityService activityService;
    private final ServiceTaskService serviceTaskService;
    private final VolunteerInfoService volunteerInfoService;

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
     * 获取社区首页统计
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        UserPrincipal user = getCurrentUser();
        boolean isSuper = user.isSuperAdmin();

        if (isSuper) {
            return Result.error("超级管理员无社区统计权限");
        }

        Long communityId = getCurrentCommunityId();
        if (communityId == null) {
            return Result.error("未找到所属社区");
        }
        return buildCommunityStats(communityId);
    }

    private Result<Map<String, Object>> buildCommunityStats(Long communityId) {
        long elderCount = sysUserService.lambdaQuery()
                .eq(SysUser::getCommunityId, communityId).count();
        long taskCount = serviceTaskService.lambdaQuery()
                .eq(ServiceTask::getCommunityId, communityId).count();
        long activityCount = activityService.lambdaQuery()
                .eq(Activity::getCommunityId, communityId).count();
        long volunteerCount = volunteerInfoService.findByCommunityId(communityId).size();
        long completedTaskCount = serviceTaskService.lambdaQuery()
                .eq(ServiceTask::getCommunityId, communityId)
                .eq(ServiceTask::getStatus, "COMPLETED").count();
        long pendingTaskCount = serviceTaskService.lambdaQuery()
                .eq(ServiceTask::getCommunityId, communityId)
                .eq(ServiceTask::getStatus, "PENDING").count();
        return buildResult(elderCount, taskCount, activityCount, volunteerCount, completedTaskCount, pendingTaskCount);
    }

    private Result<Map<String, Object>> buildResult(long elderCount, long taskCount, long activityCount,
                                                     long volunteerCount, long completedTaskCount, long pendingTaskCount) {

        // 计算任务完成率
        String completionRate = "0";
        if (taskCount > 0) {
            completionRate = String.valueOf(Math.round((double) completedTaskCount / taskCount * 100));
        }

        return Result.success(Map.of(
                "totalElders", elderCount,
                "joinedElders", elderCount,
                "monthlyActivities", activityCount,
                "taskCompletionRate", completionRate,
                "taskCount", taskCount,
                "completedTaskCount", completedTaskCount,
                "pendingTaskCount", pendingTaskCount,
                "volunteerCount", volunteerCount
        ));
    }
}
