package com.elder.health.controller.elder;

import com.elder.health.common.result.Result;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.HealthActivity;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.HealthActivityService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/elder/activity")
@RequiredArgsConstructor
public class ActivityController {

    private final HealthActivityService healthActivityService;
    private final ElderInfoService elderInfoService;

    private ElderInfo getCurrentElder() {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        ElderInfo elder = elderInfoService.findByUserId(principal.getUserId());
        if (elder == null) {
            throw new RuntimeException("未找到老人信息");
        }
        return elder;
    }

    @GetMapping("/today")
    public Result<HealthActivity> getToday() {
        ElderInfo elder = getCurrentElder();
        HealthActivity healthActivity = healthActivityService.lambdaQuery()
                .eq(HealthActivity::getElderId, elder.getId())
                .eq(HealthActivity::getActivityDate, LocalDate.now())
                .orderByDesc(HealthActivity::getActivityDate)
                .last("LIMIT 1")
                .one();
        if(healthActivity.getCreatedAt().isAfter(LocalDateTime.now().with(LocalTime.MIN))){
            healthActivity.setIsTodayUse(true);
        }
        return Result.success(healthActivity);
    }

    @GetMapping("/trend")
    public Result<List<HealthActivity>> getTrend(@RequestParam(required = false, defaultValue = "7") Integer days) {
        ElderInfo elder = getCurrentElder();
        LocalDate startDate = LocalDate.now().minusDays(days);
        List<HealthActivity> list = healthActivityService.lambdaQuery()
                .eq(HealthActivity::getElderId, elder.getId())
                .ge(HealthActivity::getActivityDate, startDate)
                .orderByDesc(HealthActivity::getActivityDate)
                .list();
        return Result.success(list);
    }

    @PostMapping
    public Result<Void> record(@RequestBody HealthActivity activity) {
        ElderInfo elder = getCurrentElder();
        activity.setElderId(elder.getId());
        // 活动日期默认当天
        if (activity.getActivityDate() == null) {
            activity.setActivityDate(LocalDate.now());
        }
        activity.setRecordedAt(LocalDateTime.now());
        // 一天只能一条，当天第二次录入视为更新
        HealthActivity existing = healthActivityService.lambdaQuery()
                .eq(HealthActivity::getElderId, elder.getId())
                .eq(HealthActivity::getActivityDate, activity.getActivityDate())
                .one();
        if (existing != null) {
            activity.setId(existing.getId());
            healthActivityService.updateById(activity);
        } else {
            healthActivityService.save(activity);
        }
        return Result.success();
    }
}
