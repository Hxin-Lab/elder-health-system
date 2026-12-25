package com.elder.health.controller.family;

import com.elder.health.common.result.Result;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import com.elder.health.service.impl.HealthMonitorService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/family/health")
@RequiredArgsConstructor
public class FamilyHealthController {

    private final FamilyBindingService familyBindingService;
    private final HealthVitalSignsService healthVitalSignsService;
    private final HealthSleepService healthSleepService;
    private final HealthActivityService healthActivityService;
    private final ElderInfoService elderInfoService;
    private final HealthMonitorService healthMonitorService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    // 校验该家属是否有权限操作该长者
    private boolean canAccessElder(Long elderId) {
        UserPrincipal user = getCurrentUser();
        return familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, user.getUserId())
                .eq(FamilyBinding::getElderId, elderId)
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .count() > 0;
    }

    // 体征录入
    @PostMapping("/elder/{elderId}/vital-signs")
    public Result<Void> recordVitalSigns(@PathVariable Long elderId,
                                         @RequestBody HealthVitalSigns vital) {
        if (!canAccessElder(elderId)) return Result.error("无权操作该长者");
        vital.setElderId(elderId);
        if (vital.getRecordedAt() == null) vital.setRecordedAt(LocalDateTime.now());
        // 设置 value 字段（数据库必填）
        if (vital.getValue() == null || vital.getValue().isBlank()) {
            String type = vital.getType();
            if ("BP".equals(type)) vital.setValue(vital.getSystolic() + "/" + vital.getDiastolic());
            else if ("GLU".equals(type)) vital.setValue(vital.getBloodSugar() != null ? vital.getBloodSugar().toString() : "");
            else if ("HR".equals(type)) vital.setValue(vital.getHeartRate() != null ? vital.getHeartRate().toString() : "");
            else vital.setValue("");
        }
        healthVitalSignsService.save(vital);

        String type = vital.getType();
        if ("BP".equals(type)) healthMonitorService.checkBloodPressure(vital);
        else if ("GLU".equals(type)) healthMonitorService.checkBloodSugar(vital);
        else if ("HR".equals(type)) healthMonitorService.checkHeartRate(vital);
        return Result.success();
    }

    // 睡眠录入
    @PostMapping("/elder/{elderId}/sleep")
    public Result<Void> recordSleep(@PathVariable Long elderId,
                                    @RequestBody HealthSleep sleep) {
        if (!canAccessElder(elderId)) return Result.error("无权操作该长者");
        sleep.setElderId(elderId);
        if (sleep.getSleepDate() == null) sleep.setSleepDate(LocalDate.now());
        if (sleep.getRecordedAt() == null) sleep.setRecordedAt(LocalDateTime.now());

        HealthSleep existing = healthSleepService.lambdaQuery()
                .eq(HealthSleep::getElderId, elderId)
                .eq(HealthSleep::getSleepDate, sleep.getSleepDate())
                .one();
        if (existing != null) {
            sleep.setId(existing.getId());
            healthSleepService.updateById(sleep);
        } else {
            healthSleepService.save(sleep);
        }
        healthMonitorService.checkSleep(sleep);
        return Result.success();
    }

    // 活动录入
    @PostMapping("/elder/{elderId}/activity")
    public Result<Void> recordActivity(@PathVariable Long elderId,
                                       @RequestBody HealthActivity activity) {
        if (!canAccessElder(elderId)) return Result.error("无权操作该长者");
        activity.setElderId(elderId);
        if (activity.getActivityDate() == null) activity.setActivityDate(LocalDate.now());
        activity.setRecordedAt(LocalDateTime.now());

        HealthActivity existing = healthActivityService.lambdaQuery()
                .eq(HealthActivity::getElderId, elderId)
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
