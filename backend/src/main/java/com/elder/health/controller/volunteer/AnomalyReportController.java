package com.elder.health.controller.volunteer;

import com.elder.health.common.result.Result;
import com.elder.health.entity.AlertRecord;
import com.elder.health.entity.EmergencyEvent;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.AlertRecordService;
import com.elder.health.service.EmergencyEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/volunteer/anomaly")
@RequiredArgsConstructor
public class AnomalyReportController {

    private final AlertRecordService alertRecordService;
    private final EmergencyEventService emergencyEventService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /**
     * 报告异常
     */
    @PostMapping("/report")
    public Result<Map<String, Object>> reportAnomaly(@RequestBody Map<String, Object> request) {
        UserPrincipal user = getCurrentUser();

        Long elderId = request.get("elderId") != null ? Long.valueOf(request.get("elderId").toString()) : null;
        String alertType = (String) request.getOrDefault("alertType", "ANOMALY");
        String alertLevel = (String) request.getOrDefault("alertLevel", "MEDIUM");
        String alertContent = (String) request.get("alertContent");
        String location = (String) request.get("location");
        String eventName = (String) request.getOrDefault("eventName", "志愿者异常上报");

        // 创建消息记录
        AlertRecord alert = new AlertRecord();
        alert.setElderId(elderId);
        alert.setAlertType(alertType);
        alert.setAlertLevel(alertLevel);
        alert.setContent(alertContent);
        alert.setSource("VOLUNTEER_REPORT");
        alert.setStatus("PENDING");
        alert.setCreatedAt(LocalDateTime.now());
        alertRecordService.save(alert);

        // 创建紧急事件
        EmergencyEvent event = new EmergencyEvent();
        event.setEventType(alertType);
        event.setSeverity(alertLevel);
        event.setLocation(location);
        event.setDescription(alertContent);
        event.setTriggerId(user.getUserId());
        event.setTriggerType("VOLUNTEER");
        event.setStatus("PENDING");
        event.setCreatedAt(LocalDateTime.now());
        emergencyEventService.save(event);

        return Result.success("异常上报成功", Map.of("alertId", alert.getId(), "eventId", event.getId()));
    }
}
