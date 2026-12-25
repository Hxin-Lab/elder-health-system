package com.elder.health.controller.elder;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.entity.Activity;
import com.elder.health.entity.ActivityRegistration;
import com.elder.health.entity.ElderInfo;
import com.elder.health.security.UserPrincipal;
import com.elder.health.common.result.Result;
import com.elder.health.service.ActivityRegistrationService;
import com.elder.health.service.ActivityService;
import com.elder.health.service.ElderInfoService;
import com.elder.health.entity.*;
import com.elder.health.common.enums.ActivityStatus;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/elder/activities")
@RequiredArgsConstructor
public class ActivityControllerCommunity {

    private final ActivityService activityService;
    private final ActivityRegistrationService activityRegistrationService;
    private final ElderInfoService elderInfoService;
    private final SysUserService sysUserService;

    private ElderInfo getCurrentElder() {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        ElderInfo elder = elderInfoService.findByUserId(principal.getUserId());
        if (elder == null) {
            throw new RuntimeException("未找到老人信息");
        }
        return elder;
    }

    private List<Long> getElderCommunityIds(ElderInfo elder) {
        SysUser user = sysUserService.getById(elder.getUserId());
        if (user == null || user.getCommunityId() == null) {
            throw new RuntimeException("老人未绑定社区");
        }
        return List.of(user.getCommunityId());
    }

    @GetMapping("/list")
    public Result<?> list(@RequestParam(defaultValue = "available") String type,
                          @RequestParam(defaultValue = "1") long page,
                          @RequestParam(defaultValue = "10") long pageSize) {
        ElderInfo elder = getCurrentElder();
        List<Long> communityIds = getElderCommunityIds(elder);

        if ("mine".equals(type)) {
            // 已报名的活动（分页）
            Page<ActivityRegistration> regPage = activityRegistrationService.lambdaQuery()
                    .eq(ActivityRegistration::getElderId, elder.getId())
                    .orderByDesc(ActivityRegistration::getCreatedAt)
                    .page(new Page<>(page, pageSize));

            List<ActivityRegistration> regs = regPage.getRecords();
            if (regs.isEmpty()) {
                return PageResult.success(List.of(), 0, page, pageSize);
            }

            List<Long> activityIds = regs.stream()
                    .map(ActivityRegistration::getActivityId).collect(Collectors.toList());

            // 保持报名顺序
            List<Activity> rawList = activityService.lambdaQuery()
                    .in(Activity::getId, activityIds)
                    .list();
            Map<Long, Activity> activityMap = new LinkedHashMap<>();
            for (Activity a : rawList) {
                activityMap.put(a.getId(), a);
            }
            List<Activity> list = new ArrayList<>();
            for (Long aid : activityIds) {
                Activity a = activityMap.get(aid);
                if (a != null) list.add(a);
            }

            // 补充已报名人数
            for (Activity act : list) {
                long cnt = activityRegistrationService.lambdaQuery()
                        .eq(ActivityRegistration::getActivityId, act.getId())
                        .count();
                act.setCurrentCount((int) cnt);
            }

            return PageResult.success(list, regPage.getTotal(), page, pageSize);
        }

        // 可报名：状态为 UPCOMING，并且报名截止时间未过（或没有截止时间）
        LocalDateTime now = LocalDateTime.now();
        List<Activity> list = activityService.lambdaQuery()
                .in(Activity::getCommunityId, communityIds)
                .eq(Activity::getStatus, ActivityStatus.UPCOMING.name())
                .and(w -> w.isNull(Activity::getRegistrationDeadline)
                        .or().ge(Activity::getRegistrationDeadline, now))
                .orderByDesc(Activity::getStartTime)
                .list();

        // 补充已报名人数
        for (Activity act : list) {
            long count = activityRegistrationService.lambdaQuery()
                    .eq(ActivityRegistration::getActivityId, act.getId())
                    .count();
            act.setCurrentCount((int) count);
        }

        return Result.success(list);
    }

    @GetMapping("/{id}")
    public Result<Activity> detail(@PathVariable Long id) {
        ElderInfo elder = getCurrentElder();
        Activity activity = activityService.getById(id);
        if (activity == null) {
            return Result.error("活动不存在");
        }
        List<Long> communityIds = getElderCommunityIds(elder);
        if (!communityIds.contains(activity.getCommunityId())) {
            return Result.error("无权查看该活动");
        }
        return Result.success(activity);
    }

    @PostMapping("/{id}/register")
    public Result<Void> register(@PathVariable Long id) {
        ElderInfo elder = getCurrentElder();
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();

        Activity activity = activityService.getById(id);
        if (activity == null) {
            return Result.error("活动不存在");
        }

        // 检查最近报名活动
        long count = activityRegistrationService.lambdaQuery()
                .eq(ActivityRegistration::getActivityId, id)
                .eq(ActivityRegistration::getElderId, elder.getId())
                .count();
        if (count > 0) {
            return Result.error("已报名该活动");
        }

        // 检查活动名额
        if (activity.getMaxParticipants() != null && activity.getMaxParticipants() > 0
                && activity.getCurrentCount() != null
                && activity.getCurrentCount() >= activity.getMaxParticipants()) {
            return Result.error("活动名额已满");
        }

        ActivityRegistration registration = new ActivityRegistration();
        registration.setActivityId(id);
        registration.setElderId(elder.getId());
        registration.setRegistrantId(principal.getUserId());
        registration.setStatus("REGISTERED");
        registration.setCreatedAt(LocalDateTime.now());
        activityRegistrationService.save(registration);

        // 增长报名人数
        int newCount = (activity.getCurrentCount() == null ? 0 : activity.getCurrentCount()) + 1;
        activity.setCurrentCount(newCount);
        activityService.updateById(activity);

        return Result.success();
    }

    @GetMapping("/my-registrations")
    public Result<List<ActivityRegistration>> myRegistrations() {
        ElderInfo elder = getCurrentElder();
        List<ActivityRegistration> list = activityRegistrationService.lambdaQuery()
                .eq(ActivityRegistration::getElderId, elder.getId())
                .orderByDesc(ActivityRegistration::getCreatedAt)
                .list();
        return Result.success(list);
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable Long id) {
        ElderInfo elder = getCurrentElder();

        ActivityRegistration registration = activityRegistrationService.lambdaQuery()
                .eq(ActivityRegistration::getActivityId, id)
                .eq(ActivityRegistration::getElderId, elder.getId())
                .one();
        if (registration == null) {
            return Result.error("未报名该活动");
        }

        activityRegistrationService.removeById(registration.getId());

        Activity activity = activityService.getById(id);
        if (activity != null) {
            int newCount = Math.max(0, (activity.getCurrentCount() == null ? 0 : activity.getCurrentCount()) - 1);
            activity.setCurrentCount(newCount);
            activityService.updateById(activity);
        }

        return Result.success();
    }
}
