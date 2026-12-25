package com.elder.health.service.impl;

import com.elder.health.entity.*;
import com.elder.health.common.enums.RiskLevel;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class HealthMonitorService {

    private final ElderRiskLayerService elderRiskLayerService;

    // 检测血压异常，异常则插入风险记录
    public void checkBloodPressure(HealthVitalSigns vital) {
        if (vital.getSystolic() == null || vital.getDiastolic() == null) return;
        int sys = vital.getSystolic(), dia = vital.getDiastolic();
        String riskLevel = null;
        StringBuilder basis = new StringBuilder("血压：收缩压" + sys + "mmHg 舒张压" + dia + "mmHg，");

        if (sys >= 180 || dia >= 110) {
            riskLevel = RiskLevel.RED.name(); basis.append("3级高血压(重度)");
        } else if (sys >= 160 || dia >= 100) {
            riskLevel = RiskLevel.YELLOW.name(); basis.append("2级高血压(中度)");
        } else if (sys >= 140 || dia >= 90) {
            riskLevel = RiskLevel.BLUE.name(); basis.append("1级高血压(轻度)");
        } else if (sys <= 90 || dia <= 60) {
            riskLevel = RiskLevel.YELLOW.name(); basis.append("低血压");
        }
        if (riskLevel != null) {
            saveRisk(vital.getElderId(), riskLevel, basis.toString());
        }
    }

    // 检测血糖异常
    public void checkBloodSugar(HealthVitalSigns vital) {
        if (vital.getBloodSugar() == null) return;
        double glu = vital.getBloodSugar().doubleValue();
        String riskLevel = null;
        StringBuilder basis = new StringBuilder("血糖：" + glu + "mmol/L，");

        if (glu >= 16.7) {
            riskLevel = RiskLevel.RED.name(); basis.append("严重高血糖");
        } else if (glu >= 11.1) {
            riskLevel = RiskLevel.YELLOW.name(); basis.append("高血糖");
        } else if (glu >= 7.0) {
            riskLevel = RiskLevel.BLUE.name(); basis.append("血糖偏高");
        } else if (glu <= 3.0) {
            riskLevel = RiskLevel.RED.name(); basis.append("严重低血糖");
        } else if (glu <= 3.9) {
            riskLevel = RiskLevel.YELLOW.name(); basis.append("低血糖");
        }
        if (riskLevel != null) {
            saveRisk(vital.getElderId(), riskLevel, basis.toString());
        }
    }

    // 检测心率异常
    public void checkHeartRate(HealthVitalSigns vital) {
        if (vital.getHeartRate() == null) return;
        int hr = vital.getHeartRate();
        String riskLevel = null;
        StringBuilder basis = new StringBuilder("心率：" + hr + "bpm，");

        if (hr >= 120) {
            riskLevel = RiskLevel.RED.name(); basis.append("心动过速(重度)");
        } else if (hr >= 100) {
            riskLevel = RiskLevel.YELLOW.name(); basis.append("心动过速");
        } else if (hr <= 50) {
            riskLevel = RiskLevel.RED.name(); basis.append("心动过缓(重度)");
        } else if (hr <= 60) {
            riskLevel = RiskLevel.BLUE.name(); basis.append("心动过缓");
        }
        if (riskLevel != null) {
            saveRisk(vital.getElderId(), riskLevel, basis.toString());
        }
    }

    // 检测睡眠异常
    public void checkSleep(HealthSleep sleep) {
        if (sleep.getTotalMinutes() == null) return;
        int mins = sleep.getTotalMinutes();
        String riskLevel = null;
        StringBuilder basis = new StringBuilder("睡眠时长：" + (mins / 60) + "h" + (mins % 60) + "min，");

        if (mins <= 180) {
            riskLevel = RiskLevel.RED.name(); basis.append("严重睡眠不足");
        } else if (mins <= 240) {
            riskLevel = RiskLevel.YELLOW.name(); basis.append("睡眠不足");
        } else if (mins >= 720) {
            riskLevel = RiskLevel.BLUE.name(); basis.append("睡眠过多");
        }
        if (riskLevel != null) {
            saveRisk(sleep.getElderId(), riskLevel, basis.toString());
        }
    }

    private void saveRisk(Long elderId, String riskLevel, String basis) {
        ElderRiskLayer risk = new ElderRiskLayer();
        risk.setElderId(elderId);
        risk.setRiskLevel(riskLevel);
        risk.setRiskScore(BigDecimal.valueOf(RiskLevel.scoreOf(riskLevel)));
        risk.setAssessmentBasis(basis);
        risk.setAssessedAt(LocalDateTime.now());
        risk.setCreatedAt(LocalDateTime.now());
        elderRiskLayerService.save(risk);
        log.info("检测到异常风险: elderId={}, level={}, basis={}", elderId, riskLevel, basis);
    }



}
