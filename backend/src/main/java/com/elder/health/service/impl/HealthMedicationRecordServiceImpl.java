package com.elder.health.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.HealthMedicationRecord;
import com.elder.health.mapper.HealthMedicationRecordMapper;
import com.elder.health.service.HealthMedicationRecordService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class HealthMedicationRecordServiceImpl extends ServiceImpl<HealthMedicationRecordMapper, HealthMedicationRecord> implements HealthMedicationRecordService {

    @Override
    public HealthMedicationRecord punchCard(Long medicationId, Long elderId, Long operatorId, String source) {
        HealthMedicationRecord record = new HealthMedicationRecord();
        record.setMedicationId(medicationId);
        record.setElderId(elderId);
        LocalDateTime now = LocalDateTime.now();
        record.setScheduledTime(now);
        record.setTakenTime(now);
        record.setStatus("TAKEN");
        record.setSource(source);
        record.setOperatorId(operatorId);
        record.setCreatedAt(now);
        baseMapper.insert(record);
        return record;
    }

    @Override
    public List<HealthMedicationRecord> findTodayRecordsByMedicationId(Long medicationId) {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<HealthMedicationRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HealthMedicationRecord::getMedicationId, medicationId)
                .ge(HealthMedicationRecord::getTakenTime, today.atStartOfDay())
                .le(HealthMedicationRecord::getTakenTime, today.atTime(LocalTime.MAX))
                .orderByAsc(HealthMedicationRecord::getTakenTime);
        return baseMapper.selectList(wrapper);
    }

    @Override
    public int getDailyLimit(String frequency) {
        if (frequency == null) return 1;
        // Parse "每日N次" pattern
        Pattern p = Pattern.compile("每日([一二两三四五六七八九十百千]+|\\d+)次");
        Matcher m = p.matcher(frequency);
        if (m.find()) {
            String numStr = m.group(1);
            return chineseNumberToInt(numStr);
        }
        if (frequency.contains("每日一次") || frequency.contains("每天一次")) return 1;
        if (frequency.contains("每周")) return 1; // 每周一次按每天最多1次算
        if (frequency.contains("按需")) return 999; // 按需不限
        return 1;
    }

    private int chineseNumberToInt(String num) {
        try {
            return Integer.parseInt(num);
        } catch (NumberFormatException e) {
            switch (num) {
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

    @Override
    public List<HealthMedicationRecord> checkMissedDoses() {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<HealthMedicationRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(HealthMedicationRecord::getCreatedAt, today.atStartOfDay())
                .le(HealthMedicationRecord::getCreatedAt, today.atTime(LocalTime.MAX));
        return baseMapper.selectList(wrapper);
    }
}
