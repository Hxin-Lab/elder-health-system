package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.entity.HealthVitalSigns;
import java.time.LocalDate;
import java.util.List;

public interface HealthVitalSignsService extends IService<HealthVitalSigns> {
    HealthVitalSigns findLatestByElderIdAndType(Long elderId, String type);
    List<HealthVitalSigns> findTrend(Long elderId, String type, LocalDate startDate, LocalDate endDate);
}
