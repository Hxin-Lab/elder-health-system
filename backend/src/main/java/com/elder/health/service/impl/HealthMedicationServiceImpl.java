package com.elder.health.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.HealthMedication;
import com.elder.health.entity.HealthMedicationRecord;
import com.elder.health.mapper.HealthMedicationMapper;
import com.elder.health.mapper.HealthMedicationRecordMapper;
import com.elder.health.service.HealthMedicationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class HealthMedicationServiceImpl extends ServiceImpl<HealthMedicationMapper, HealthMedication> implements HealthMedicationService {

    @Autowired
    private HealthMedicationRecordMapper healthMedicationRecordMapper;

    @Override
    public List<HealthMedication> findByElderId(Long elderId) {
        LambdaQueryWrapper<HealthMedication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HealthMedication::getElderId, elderId)
                .orderByDesc(HealthMedication::getStatus)
                .orderByDesc(HealthMedication::getCreatedAt);
        return baseMapper.selectList(wrapper);
    }

    @Override
    public Map<String, Object> getComplianceStats(Long elderId) {
        List<HealthMedication> allMeds = findByElderId(elderId);
        LocalDate today = LocalDate.now();

        // 只统计启用的药品
        List<HealthMedication> activeMeds = allMeds.stream()
                .filter(m -> m.getStatus() == null || m.getStatus() == 1)
                .collect(Collectors.toList());

        int total = activeMeds.size();
        int todayDue = 0;
        int todayTaken = 0;

        for (HealthMedication med : activeMeds) {
            int dailyLimit = getDailyLimit(med.getFrequency());
            todayDue += dailyLimit;

            // 查询今日已打卡次数
            LambdaQueryWrapper<HealthMedicationRecord> recordWrapper = new LambdaQueryWrapper<>();
            recordWrapper.eq(HealthMedicationRecord::getMedicationId, med.getId())
                    .eq(HealthMedicationRecord::getStatus, "TAKEN")
                    .ge(HealthMedicationRecord::getTakenTime, today.atStartOfDay())
                    .le(HealthMedicationRecord::getTakenTime, today.atTime(LocalTime.MAX));
            long count = healthMedicationRecordMapper.selectCount(recordWrapper);
            todayTaken += (int) count;
        }

        int todayMissed = Math.max(0, todayDue - todayTaken);

        Map<String, Object> stats = new HashMap<>();
        stats.put("total", total);
        stats.put("todayDue", todayDue);
        stats.put("todayTaken", todayTaken);
        stats.put("todayMissed", todayMissed);
        return stats;
    }

    private int getDailyLimit(String frequency) {
        if (frequency == null) return 1;
        java.util.regex.Pattern p = java.util.regex.Pattern.compile("每日([一二两三四五六七八九十百千]+|\\d+)次");
        java.util.regex.Matcher m = p.matcher(frequency);
        if (m.find()) {
            String numStr = m.group(1);
            try { return Integer.parseInt(numStr); } catch (NumberFormatException e) {
                switch (numStr) {
                    case "一": return 1;
                    case "两":
                    case "二": return 2;
                    case "三": return 3;
                    case "四": return 4;
                    case "五": return 5;
                    case "六": return 6;
                    case "七": return 7;
                    case "八": return 8;
                    case "九": return 9;
                    case "十": return 10;
                    default: return 1;
                }
            }
        }
        if (frequency.contains("每日一次") || frequency.contains("每天一次")) return 1;
        if (frequency.contains("每周")) return 1;
        if (frequency.contains("按需")) return 0; // 按需不纳入应服统计
        return 1;
    }
}
