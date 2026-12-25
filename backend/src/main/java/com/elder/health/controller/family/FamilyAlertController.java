package com.elder.health.controller.family;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/family/alerts")
@RequiredArgsConstructor
public class FamilyAlertController {

    private final FamilyBindingService familyBindingService;
    private final AlertRecordService alertRecordService;
    private final ElderInfoService elderInfoService;
    private final SysUserService sysUserService;
    private final ElderRiskLayerService elderRiskLayerService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    private List<Long> approvedElderIds() {
        return familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, getCurrentUser().getUserId())
                .eq(FamilyBinding::getAuditStatus, "APPROVED").list().stream()
                .map(FamilyBinding::getElderId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
    }

    @GetMapping("/counts")
    public Result<Map<String, Long>> counts() {
        List<Long> elderIds = approvedElderIds();
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String type : List.of("total", "VITAL_SIGN", "MEDICATION", "SOS")) counts.put(type, 0L);
        if (elderIds.isEmpty()) return Result.success(counts);
        List<AlertRecord> records = alertRecordService.list(new LambdaQueryWrapper<AlertRecord>()
                .in(AlertRecord::getElderId, elderIds));
        counts.put("total", (long) records.size());
        for (AlertRecord record : records) {
            if (record.getAlertType() != null) counts.merge(record.getAlertType(), 1L, Long::sum);
        }
        return Result.success(counts);
    }

    @PutMapping("/read-all")
    public Result<Void> markAllRead(@RequestBody(required = false) Map<String, String> params) {
        List<Long> elderIds = approvedElderIds();
        if (elderIds.isEmpty()) return Result.success();
        String type = params == null ? null : params.get("type");
        // 阅读与处置分开，不能把尚未处理的 SOS 标成已解决。
        alertRecordService.update(new LambdaUpdateWrapper<AlertRecord>()
                .in(AlertRecord::getElderId, elderIds).eq(AlertRecord::getStatus, "UNREAD")
                .eq(type != null && !type.isBlank(), AlertRecord::getAlertType, type)
                .set(AlertRecord::getStatus, "READ"));
        return Result.success("已标为已读");
    }

    /**
     * 获取绑定长者信息
     */
    @GetMapping("/list")
    public Result<?> listAlerts(@RequestParam(defaultValue = "1") int page,
                                @RequestParam(defaultValue = "20") int pageSize,
                                @RequestParam(required = false) String type) {
        UserPrincipal user = getCurrentUser();
        List<FamilyBinding> bindings = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, user.getUserId())
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .list();
        List<Long> elderIds = bindings.stream().map(FamilyBinding::getElderId).collect(Collectors.toList());
        if (elderIds.isEmpty()) return PageResult.success(List.of(), 0, page, pageSize);

        LambdaQueryWrapper<AlertRecord> wrapper = new LambdaQueryWrapper<AlertRecord>()
                .in(AlertRecord::getElderId, elderIds);
        if (type != null && !type.isBlank()) wrapper.eq(AlertRecord::getAlertType, type);
        wrapper.orderByDesc(AlertRecord::getCreatedAt);

        Page<AlertRecord> alertPage = alertRecordService.page(new Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> result = alertPage.getRecords().stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("elderId", a.getElderId());
            m.put("title", a.getTitle());
            m.put("content", a.getContent());
            m.put("type", a.getAlertType());
            m.put("level", a.getAlertLevel());
            m.put("isRead", "UNREAD".equals(a.getStatus()) ? false : true);
            m.put("createdAt", a.getCreatedAt());
            ElderInfo ei = elderInfoService.getById(a.getElderId());
            SysUser eu = ei != null ? sysUserService.getById(ei.getUserId()) : null;
            m.put("elderName", eu != null ? eu.getRealName() : "");
            return m;
        }).collect(Collectors.toList());

        return PageResult.success(result, alertPage.getTotal(), page, pageSize);
    }

    /**
     * 家属端风险记录（绑定长者的 elder_risk_layer）
     */
    @GetMapping("/risks")
    public Result<?> listRisks(@RequestParam(defaultValue = "1") int page,
                               @RequestParam(defaultValue = "10") int pageSize) {
        UserPrincipal user = getCurrentUser();
        List<FamilyBinding> bindings = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, user.getUserId())
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .list();
        List<Long> elderIds = bindings.stream().map(FamilyBinding::getElderId).collect(Collectors.toList());
        if (elderIds.isEmpty()) return PageResult.success(List.of(), 0, page, pageSize);

        Page<ElderRiskLayer> riskPage = elderRiskLayerService.lambdaQuery()
                .in(ElderRiskLayer::getElderId, elderIds)
                .orderByDesc(ElderRiskLayer::getAssessedAt)
                .page(new Page<>(page, pageSize));

        List<Map<String, Object>> result = riskPage.getRecords().stream().map(r -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("elderId", r.getElderId());
            m.put("riskLevel", r.getRiskLevel());
            m.put("riskScore", r.getRiskScore());
            m.put("assessmentBasis", r.getAssessmentBasis());
            m.put("assessedAt", r.getAssessedAt());
            ElderInfo ei = elderInfoService.getById(r.getElderId());
            SysUser eu = ei != null ? sysUserService.getById(ei.getUserId()) : null;
            m.put("elderName", eu != null ? eu.getRealName() : "");
            return m;
        }).collect(Collectors.toList());

        return PageResult.success(result, riskPage.getTotal(), page, pageSize);
    }

    /**
     * 读取提示
     */
    @PutMapping("/{id}/read")
    public Result<Void> markAsRead(@PathVariable Long id) {
        AlertRecord alert = alertRecordService.getById(id);
        if (alert == null) {
            return Result.error("提示未找到");
        }
        if (!approvedElderIds().contains(alert.getElderId())) return Result.forbidden("无权访问该长者的告警");
        alertRecordService.update(new LambdaUpdateWrapper<AlertRecord>()
                .eq(AlertRecord::getId, id).eq(AlertRecord::getStatus, "UNREAD")
                .set(AlertRecord::getStatus, "READ"));
        return Result.success();
    }
}
