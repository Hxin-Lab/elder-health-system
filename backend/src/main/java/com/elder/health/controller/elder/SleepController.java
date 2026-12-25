package com.elder.health.controller.elder;

import com.elder.health.common.result.Result;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.HealthSleep;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.HealthSleepService;
import com.elder.health.service.impl.HealthMonitorService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/elder/sleep")
@RequiredArgsConstructor
public class SleepController {

    private final HealthSleepService healthSleepService;
    private final ElderInfoService elderInfoService;
    private final HealthMonitorService healthMonitorService;

    private ElderInfo getCurrentElder() {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        ElderInfo elder = elderInfoService.findByUserId(principal.getUserId());
        if (elder == null) {
            throw new RuntimeException("未找到老人信息");
        }
        return elder;
    }

    @GetMapping("/latest")
    public Result<HealthSleep> getLatest() {
        ElderInfo elder = getCurrentElder();
        HealthSleep record = healthSleepService.lambdaQuery()
                .eq(HealthSleep::getElderId, elder.getId())
                .orderByDesc(HealthSleep::getSleepDate)
                .last("LIMIT 1")
                .one();
        if(record.getCreatedAt().isAfter(LocalDateTime.now().with(LocalTime.MIN))){
            record.setIsTodayUse(true);
        }
        return Result.success(record);
    }

    @PostMapping
    public Result<Void> record(@RequestBody HealthSleep sleep) {
        ElderInfo elder = getCurrentElder();
        sleep.setElderId(elder.getId());
        // 睡眠日期默认当天
        if (sleep.getSleepDate() == null) {
            sleep.setSleepDate(LocalDate.now());
        }
        if (sleep.getRecordedAt() == null) {
            sleep.setRecordedAt(LocalDateTime.now());
        }
        // 一天只能一条，当天第二次录入视为更新
        HealthSleep existing = healthSleepService.lambdaQuery()
                .eq(HealthSleep::getElderId, elder.getId())
                .eq(HealthSleep::getSleepDate, sleep.getSleepDate())
                .one();
        if (existing != null) {
            sleep.setId(existing.getId());
            healthSleepService.updateById(sleep);
        } else {
            healthSleepService.save(sleep);
        }
        // 异常检测
        healthMonitorService.checkSleep(sleep);
        return Result.success();
    }

    @GetMapping("/trend")
    public Result<List<HealthSleep>> getTrend(@RequestParam(required = false, defaultValue = "7") Integer days) {
        ElderInfo elder = getCurrentElder();
        LocalDate startDate = LocalDate.now().minusDays(days);
        List<HealthSleep> list = healthSleepService.lambdaQuery()
                .eq(HealthSleep::getElderId, elder.getId())
                .ge(HealthSleep::getSleepDate, startDate)
                .orderByDesc(HealthSleep::getSleepDate)
                .list();
        return Result.success(list);
    }
}
