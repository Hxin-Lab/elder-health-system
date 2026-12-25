package com.elder.health.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.HealthVitalSigns;
import com.elder.health.mapper.HealthVitalSignsMapper;
import com.elder.health.service.HealthVitalSignsService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class HealthVitalSignsServiceImpl extends ServiceImpl<HealthVitalSignsMapper, HealthVitalSigns> implements HealthVitalSignsService {

    private String mapType(String type) {
        if (type == null) return null;
        return switch (type) {
            case "blood_pressure" -> "BP";
            case "blood_sugar" -> "GLU";
            case "heart_rate" -> "HR";
            case "blood_oxygen" -> "SPO2";
            case "temperature" -> "TEMP";
            default -> type;
        };
    }

    @Override
    public HealthVitalSigns findLatestByElderIdAndType(Long elderId, String type) {
        LambdaQueryWrapper<HealthVitalSigns> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HealthVitalSigns::getElderId, elderId)
                .eq(HealthVitalSigns::getType, mapType(type))
                .orderByDesc(HealthVitalSigns::getRecordedAt)
                .last("LIMIT 1");
        HealthVitalSigns healthVitalSigns = baseMapper.selectOne(wrapper);
        if (healthVitalSigns == null) return null;
        // 补录旧数据仍属于实际测量日，不能按入库时间限制当天录入。
        LocalDateTime measuredAt = healthVitalSigns.getRecordedAt() != null
                ? healthVitalSigns.getRecordedAt() : healthVitalSigns.getCreatedAt();
        healthVitalSigns.setIsTodayUse(measuredAt != null && measuredAt.toLocalDate().equals(LocalDate.now()));
        return healthVitalSigns;
    }

    @Override
    public List<HealthVitalSigns> findTrend(Long elderId, String type, LocalDate startDate, LocalDate endDate) {
        LambdaQueryWrapper<HealthVitalSigns> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HealthVitalSigns::getElderId, elderId)
                .eq(HealthVitalSigns::getType, mapType(type))
                .ge(HealthVitalSigns::getRecordedAt, startDate.atStartOfDay())
                .le(HealthVitalSigns::getRecordedAt, endDate.atTime(LocalTime.MAX))
                .orderByDesc(HealthVitalSigns::getRecordedAt);
        return baseMapper.selectList(wrapper);
    }
}
