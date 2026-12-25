package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.entity.HealthMedicationRecord;
import java.util.List;

public interface HealthMedicationRecordService extends IService<HealthMedicationRecord> {
    HealthMedicationRecord punchCard(Long medicationId, Long elderId, Long operatorId, String source);
    List<HealthMedicationRecord> findTodayRecordsByMedicationId(Long medicationId);
    List<HealthMedicationRecord> checkMissedDoses();
    int getDailyLimit(String frequency);
}
