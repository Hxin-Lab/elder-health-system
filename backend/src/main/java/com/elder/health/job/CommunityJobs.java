package com.elder.health.job;

import com.elder.health.entity.*;
import com.elder.health.common.enums.RiskLevel;
import com.elder.health.common.enums.ActivityStatus;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class CommunityJobs {

    private final ActivityService activityService;
    private final ElderRiskLayerService elderRiskLayerService;
    private final AlertRecordService alertRecordService;
    private final ElderInfoService elderInfoService;

    @Scheduled(fixedRate = 60_000)
    public void updateActivityStatus() {
        LocalDateTime now = LocalDateTime.now();
        List<Activity> toOngoing = activityService.lambdaQuery()
                .eq(Activity::getStatus, ActivityStatus.UPCOMING.name())
                .le(Activity::getStartTime, now)
                .list();
        for (Activity a : toOngoing) {
            a.setStatus(ActivityStatus.ONGOING.name());
            activityService.updateById(a);
        }
        List<Activity> toFinished = activityService.lambdaQuery()
                .eq(Activity::getStatus, ActivityStatus.ONGOING.name())
                .le(Activity::getEndTime, now)
                .list();
        for (Activity a : toFinished) {
            a.setStatus(ActivityStatus.FINISHED.name());
            activityService.updateById(a);
        }
    }

    @Scheduled(cron = "0 0 2 * * ?")
    public void checkHealthRiskAlert() {
        log.info("开始执行每日健康风险连续检测...");
        LocalDate today = LocalDate.now();
        LocalDate d1 = today.minusDays(1);
        LocalDate d2 = today.minusDays(2);
        LocalDate d3 = today.minusDays(3);

        List<ElderInfo> elders = elderInfoService.list();

        for (ElderInfo elder : elders) {
            boolean day1 = hasRiskOnDate(elder.getId(), d1);
            boolean day2 = hasRiskOnDate(elder.getId(), d2);
            boolean day3 = hasRiskOnDate(elder.getId(), d3);

            if (day1 && day2 && day3) {
                long exists = alertRecordService.lambdaQuery()
                        .eq(AlertRecord::getElderId, elder.getId())
                        .eq(AlertRecord::getAlertType, "VITAL_SIGN")
                        .ge(AlertRecord::getCreatedAt, today.atStartOfDay())
                        .count();
                if (exists > 0) continue;

                List<ElderRiskLayer> risks = elderRiskLayerService.lambdaQuery()
                        .eq(ElderRiskLayer::getElderId, elder.getId())
                        .ge(ElderRiskLayer::getAssessedAt, d3.atStartOfDay())
                        .orderByDesc(ElderRiskLayer::getAssessedAt)
                        .list();

                StringBuilder content = new StringBuilder("近3天连续健康异常：\n");
                for (ElderRiskLayer r : risks) {
                    content.append("· ").append(r.getAssessmentBasis()).append("\n");
                }

                String maxLevel = risks.stream()
                        .map(ElderRiskLayer::getRiskLevel)
                        .max(Comparator.comparingInt(RiskLevel::scoreOf))
                        .orElse(RiskLevel.BLUE.name());

                AlertRecord alert = new AlertRecord();
                alert.setElderId(elder.getId());
                alert.setAlertType("VITAL_SIGN");
                alert.setAlertLevel(maxLevel);
                alert.setTitle("连续健康异常预警");
                alert.setContent(content.toString());
                alert.setSource("AUTO");
                alert.setStatus("UNREAD");
                alert.setCreatedAt(LocalDateTime.now());
                alertRecordService.save(alert);
                log.info("生成预警: elderId={}, level={}", elder.getId(), maxLevel);
            }
        }
        log.info("每日健康风险连续检测完成");
    }

    private boolean hasRiskOnDate(Long elderId, LocalDate date) {
        return elderRiskLayerService.lambdaQuery()
                .eq(ElderRiskLayer::getElderId, elderId)
                .ge(ElderRiskLayer::getAssessedAt, date.atStartOfDay())
                .lt(ElderRiskLayer::getAssessedAt, date.plusDays(1).atStartOfDay())
                .count() > 0;
    }

}
