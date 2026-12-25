package com.elder.health.controller.community;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.entity.Activity;
import com.elder.health.entity.ActivityCheckin;
import com.elder.health.entity.ActivityRegistration;
import com.elder.health.entity.CommunityAdmin;
import com.elder.health.service.ActivityCheckinService;
import com.elder.health.service.ActivityRegistrationService;
import com.elder.health.service.ActivityService;
import com.elder.health.service.CommunityAdminService;
import com.elder.health.entity.*;
import com.elder.health.common.enums.ActivityStatus;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/community/activities")
@RequiredArgsConstructor
public class CommunityActivityController {

    private final ActivityService activityService;
    private final ActivityRegistrationService activityRegistrationService;
    private final ActivityCheckinService activityCheckinService;
    private final CommunityAdminService communityAdminService;
    private final ElderInfoService elderInfoService;
    private final SysUserService sysUserService;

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
     * 分页获取所有活动信息
     */
    @GetMapping("/list")
    public Result<PageResult<Activity>> listActivities(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long pageSize,
                                               @RequestParam(required = false) String type,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) String startDate,
                                               @RequestParam(required = false) String endDate) {
        UserPrincipal currentUser = getCurrentUser();
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<Activity>();
        if (!currentUser.isSuperAdmin()) {
            Long communityId = getCurrentCommunityId();
            if (communityId != null) {
                wrapper.eq(Activity::getCommunityId, communityId);
            }
        }
        if (type != null && !type.isBlank()) {
            wrapper.eq(Activity::getActivityType, type);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(Activity::getStatus, status);
        }
        if (startDate != null) wrapper.ge(Activity::getStartTime, startDate + " 00:00:00");
        if (endDate != null) wrapper.le(Activity::getEndTime, endDate + " 23:59:59");
        wrapper.orderByDesc(Activity::getCreatedAt);

        Page<Activity> activityPage = activityService.page(new Page<>(page, pageSize), wrapper);
        return PageResult.success(activityPage.getRecords(), activityPage.getTotal(), page, pageSize);
    }

    /**
     * 创建活动
     */
    @PostMapping
    public Result<Activity> createActivity(@RequestBody Activity activity) {
        UserPrincipal user = getCurrentUser();
        Long communityId = getCurrentCommunityId();
        if (communityId == null) {
            return Result.error("Community admin not found");
        }
        // 时间校验
        Result<Activity> timeErr = validateActivityTime(activity);
        if (timeErr != null) return timeErr;

        activity.setCommunityId(communityId);
        activity.setPublisherId(user.getUserId());
        if (activity.getActivityType() == null || activity.getActivityType().isBlank()) {
            activity.setActivityType("OTHER");
        }
        if (activity.getStatus() == null || activity.getStatus().isBlank()) {
            activity.setStatus(ActivityStatus.UPCOMING.name());
        }
        // 0 表示不限制人数
        if (activity.getMaxParticipants() == null || activity.getMaxParticipants() <= 0) {
            activity.setMaxParticipants(0);
        }
        // 报名截止时间默认为开始时间
        if (activity.getRegistrationDeadline() == null && activity.getStartTime() != null) {
            activity.setRegistrationDeadline(activity.getStartTime());
        }
        activity.setCreatedAt(LocalDateTime.now());
        activityService.save(activity);
        return Result.success("活动创建成功", activity);
    }

    /**
     * 更新活动
     */
    @GetMapping("/{id}")
    public Result<Activity> getActivity(@PathVariable Long id) {
        Activity activity = activityService.getById(id);
        if (activity == null) return Result.error("活动不存在");
        return Result.success(activity);
    }

    @PutMapping("/{id}")
    public Result<Activity> updateActivity(@PathVariable Long id,
                                            @RequestBody Activity activity) {
        Activity old = activityService.getById(id);
        if (old == null) return Result.error("活动不存在");
        activity.setId(id);
        activity.setCommunityId(old.getCommunityId());
        if (activity.getPublisherId() == null) activity.setPublisherId(getCurrentUser().getUserId());
        // 时间校验
        Result<Activity> timeErr = validateActivityTime(activity);
        if (timeErr != null) return timeErr;
        // 0 表示不限制人数
        if (activity.getMaxParticipants() == null || activity.getMaxParticipants() <= 0) {
            activity.setMaxParticipants(0);
        }
        // 报名截止时间默认为开始时间
        if (activity.getRegistrationDeadline() == null && activity.getStartTime() != null) {
            activity.setRegistrationDeadline(activity.getStartTime());
        }
        activity.setUpdatedAt(LocalDateTime.now());
        activityService.updateById(activity);
        return Result.success("活动更新成功", activityService.getById(id));
    }

    /**
     * 分页获取发布的活动
     */
    @GetMapping("/{id}/registrations")
    public Result<PageResult<Map<String, Object>>> getRegistrations(@PathVariable Long id,
                                                     @RequestParam(defaultValue = "1") long page,
                                                     @RequestParam(defaultValue = "10") long pageSize) {
        Page<ActivityRegistration> regPage = activityRegistrationService.page(
                new Page<>(page, pageSize),
                new LambdaQueryWrapper<ActivityRegistration>()
                        .eq(ActivityRegistration::getActivityId, id)
                        .orderByDesc(ActivityRegistration::getCreatedAt));

        List<Map<String, Object>> records = regPage.getRecords().stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("registrationId", r.getId());
            m.put("elderId", r.getElderId());
            // 查询长者姓名和电话
            ElderInfo elder = elderInfoService.getById(r.getElderId());
            if (elder != null) {
                SysUser user = sysUserService.getById(elder.getUserId());
                m.put("elderName", user != null ? user.getRealName() : "-");
                m.put("elderPhone", user != null ? user.getPhone() : "-");
            } else {
                m.put("elderName", "-");
                m.put("elderPhone", "-");
            }
            m.put("registeredAt", r.getCreatedAt());
            return m;
        }).collect(Collectors.toList());

        return PageResult.success(records, regPage.getTotal(), page, pageSize);
    }

    @PostMapping("/{id}/checkin")
    public Result<ActivityCheckin> manualCheckin(@PathVariable Long id,
                                                 @RequestParam Long elderId) {
        LambdaQueryWrapper<ActivityRegistration> regWrapper = new LambdaQueryWrapper<ActivityRegistration>()
                .eq(ActivityRegistration::getActivityId, id)
                .eq(ActivityRegistration::getElderId, elderId);
        ActivityRegistration registration = activityRegistrationService.getOne(regWrapper);
        if (registration == null) {
            return Result.error("Elder has not registered for this activity");
        }

        ActivityCheckin checkin = new ActivityCheckin();
        checkin.setActivityId(id);
        checkin.setRegistrationId(registration.getId());
        checkin.setElderId(elderId);
        checkin.setCheckinAt(LocalDateTime.now());
        checkin.setCreatedAt(LocalDateTime.now());
        activityCheckinService.save(checkin);

        return Result.success("签到成功", checkin);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteActivity(@PathVariable Long id) {
        Activity act = activityService.getById(id);
        if (act == null) return Result.error("活动不存在");

        if (act.getStartTime() != null && act.getStartTime().isBefore(java.time.LocalDateTime.now())) {
            return Result.error("活动已开始，无法删除");
        }

        long regCount = activityRegistrationService.lambdaQuery()
                .eq(ActivityRegistration::getActivityId, id).count();
        if (regCount > 0) return Result.error("该活动已有报名记录，无法删除");

        activityService.removeById(id);
        return Result.success("已删除");
    }

    // 校验活动开始/结束时间
    private Result<Activity> validateActivityTime(Activity activity) {
        if (activity.getStartTime() == null) {
            return Result.error("开始时间不能为空");
        }
        if (activity.getEndTime() == null) {
            return Result.error("结束时间不能为空");
        }
        if (activity.getStartTime().isBefore(LocalDateTime.now())) {
            return Result.error("开始时间必须晚于当前时间");
        }
        if (!activity.getEndTime().isAfter(activity.getStartTime())) {
            return Result.error("结束时间必须晚于开始时间");
        }
        return null;
    }
}
