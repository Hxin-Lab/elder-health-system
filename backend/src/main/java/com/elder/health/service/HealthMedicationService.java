package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.entity.HealthMedication;
import java.util.List;
import java.util.Map;

public interface HealthMedicationService extends IService<HealthMedication> {
    List<HealthMedication> findByElderId(Long elderId);
    Map<String, Object> getComplianceStats(Long elderId);
}
