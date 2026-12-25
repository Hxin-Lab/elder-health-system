package com.elder.health.controller.elder;

import com.elder.health.common.result.Result;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.HealthMedication;
import com.elder.health.entity.HealthMedicationRecord;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.HealthMedicationRecordService;
import com.elder.health.service.HealthMedicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/elder/medication")
@RequiredArgsConstructor
public class MedicationController {

    private final HealthMedicationService healthMedicationService;
    private final HealthMedicationRecordService healthMedicationRecordService;
    private final ElderInfoService elderInfoService;

    private ElderInfo getCurrentElder() {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        ElderInfo elder = elderInfoService.findByUserId(principal.getUserId());
        if (elder == null) {
            throw new RuntimeException("未找到老人信息");
        }
        return elder;
    }

    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list() {
        ElderInfo elder = getCurrentElder();
        List<HealthMedication> list = healthMedicationService.findByElderId(elder.getId());
        List<Map<String, Object>> result = list.stream().map(med -> {
            Map<String, Object> map = new java.util.LinkedHashMap<>();
            map.put("id", med.getId());
            map.put("elderId", med.getElderId());
            map.put("medicationName", med.getMedicationName());
            map.put("dosage", med.getDosage());
            map.put("frequency", med.getFrequency());
            map.put("timeSlot", med.getTimeSlot());
            map.put("startDate", med.getStartDate());
            map.put("endDate", med.getEndDate());
            map.put("remark", med.getRemark());
            map.put("status", med.getStatus());
            map.put("createdAt", med.getCreatedAt());

            // Today's punch info
            List<HealthMedicationRecord> todayRecords = healthMedicationRecordService.findTodayRecordsByMedicationId(med.getId());
            int dailyLimit = healthMedicationRecordService.getDailyLimit(med.getFrequency());
            map.put("todayPunchCount", todayRecords.size());
            map.put("dailyLimit", dailyLimit);
            map.put("todayPunchTimes", todayRecords.stream().map(r -> r.getTakenTime() != null ? r.getTakenTime().toString() : "").collect(java.util.stream.Collectors.toList()));
            return map;
        }).collect(java.util.stream.Collectors.toList());
        return Result.success(result);
    }

    @PostMapping
    public Result<Void> add(@RequestBody HealthMedication medication) {
        ElderInfo elder = getCurrentElder();
        medication.setElderId(elder.getId());
        healthMedicationService.save(medication);
        return Result.success();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @RequestBody HealthMedication medication) {
        ElderInfo elder = getCurrentElder();
        HealthMedication existing = healthMedicationService.getById(id);
        if (existing == null) {
            return Result.error("用药记录不存在");
        }
        if (!existing.getElderId().equals(elder.getId())) {
            return Result.error("无权修改该记录");
        }
        medication.setId(id);
        medication.setElderId(elder.getId());
        healthMedicationService.updateById(medication);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        ElderInfo elder = getCurrentElder();
        HealthMedication existing = healthMedicationService.getById(id);
        if (existing == null) {
            return Result.error("用药记录不存在");
        }
        if (!existing.getElderId().equals(elder.getId())) {
            return Result.error("无权删除该记录");
        }
        healthMedicationService.removeById(id);
        return Result.success();
    }

    /**
     * 切换用药状态
     */
    @PutMapping("/{id}/status")
    public Result<Void> toggleStatus(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        ElderInfo elder = getCurrentElder();
        HealthMedication existing = healthMedicationService.getById(id);
        if (existing == null) {
            return Result.error("用药记录不存在");
        }
        if (!existing.getElderId().equals(elder.getId())) {
            return Result.error("无权修改该记录");
        }
        Object statusObj = params.get("status");
        int newStatus = "1".equals(String.valueOf(statusObj)) ? 1 : 0;
        existing.setStatus(newStatus);
        healthMedicationService.updateById(existing);
        return Result.success(newStatus == 1 ? "已启用" : "已停用");
    }

    @GetMapping("/compliance")
    public Result<Map<String, Object>> compliance() {
        ElderInfo elder = getCurrentElder();
        Map<String, Object> stats = healthMedicationService.getComplianceStats(elder.getId());
        return Result.success(stats);
    }

    @PostMapping("/{medicationId}/punch")
    public Result<Void> punch(@PathVariable Long medicationId) {
        ElderInfo elder = getCurrentElder();

        HealthMedication med = healthMedicationService.getById(medicationId);
        if (med == null) return Result.error("药品记录不存在");
        if (med.getStatus() != null && med.getStatus() == 0) return Result.error("该药品已停用");
        int dailyLimit = healthMedicationRecordService.getDailyLimit(med.getFrequency());
        int todayCount = healthMedicationRecordService.findTodayRecordsByMedicationId(medicationId).size();
        if (todayCount >= dailyLimit) {
            return Result.error("今日用药次数已达上限");
        }
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        healthMedicationRecordService.punchCard(medicationId, elder.getId(), principal.getUserId(), "ELDER_APP");
        return Result.success();
    }
}
