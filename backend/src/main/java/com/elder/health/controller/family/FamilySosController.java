package com.elder.health.controller.family;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.FamilyBinding;
import com.elder.health.entity.SosRecord;
import com.elder.health.entity.SysUser;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.FamilyBindingService;
import com.elder.health.service.SosRecordService;
import com.elder.health.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/family/sos")
@RequiredArgsConstructor
public class FamilySosController {

    private final SosRecordService sosRecordService;
    private final FamilyBindingService familyBindingService;
    private final ElderInfoService elderInfoService;
    private final SysUserService sysUserService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /**
     * 家属查看绑定长者的 SOS 求助记录
     */
    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String status) {
        UserPrincipal user = getCurrentUser();
        List<FamilyBinding> bindings = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, user.getUserId())
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .list();
        List<Long> elderIds = bindings.stream().map(FamilyBinding::getElderId).collect(Collectors.toList());
        if (elderIds.isEmpty()) return PageResult.success(List.of(), 0L, page, pageSize);

        LambdaQueryWrapper<SosRecord> wrapper = new LambdaQueryWrapper<SosRecord>()
                .in(SosRecord::getElderId, elderIds)
                .orderByDesc(SosRecord::getCreatedAt);
        if (status != null && !status.isBlank()) wrapper.eq(SosRecord::getStatus, status);

        Page<SosRecord> sosPage = sosRecordService.page(new Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> records = sosPage.getRecords().stream().map(sos -> {
            ElderInfo elder = elderInfoService.getById(sos.getElderId());
            SysUser eu = elder != null ? sysUserService.getById(elder.getUserId()) : null;
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", sos.getId());
            map.put("elderId", sos.getElderId());
            map.put("elderName", eu != null ? eu.getRealName() : "-");
            map.put("elderPhone", eu != null ? eu.getPhone() : "-");
            map.put("location", sos.getLocation());
            map.put("latitude", sos.getLatitude());
            map.put("longitude", sos.getLongitude());
            map.put("description", sos.getDescription());
            map.put("status", sos.getStatus());
            map.put("respondedAt", sos.getRespondedAt());
            map.put("resolvedAt", sos.getResolvedAt());
            map.put("resultDesc", sos.getResultDesc());
            map.put("anomalyFlag", sos.getAnomalyFlag());
            map.put("anomalyDesc", sos.getAnomalyDesc());
            map.put("createdAt", sos.getCreatedAt());
            return map;
        }).collect(Collectors.toList());

        return PageResult.success(records, sosPage.getTotal(), page, pageSize);
    }

    /**
     * 家属确认 SOS 情况处理完毕
     */
    @PutMapping("/{id}/resolve")
    public Result<Void> resolve(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        SosRecord record = sosRecordService.getById(id);
        if (record == null) return Result.error("求助记录不存在");
        if ("RESOLVED".equals(record.getStatus())) return Result.error("已处理完毕");
        record.setStatus("RESOLVED");
        record.setResolvedAt(LocalDateTime.now());
        if (params.get("resultDesc") != null) record.setResultDesc((String) params.get("resultDesc"));
        sosRecordService.updateById(record);
        return Result.success("已确认处理完毕");
    }

    /**
     * 家属上报 SOS 异常
     */
    @PutMapping("/{id}/anomaly")
    public Result<Void> anomaly(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        SosRecord record = sosRecordService.getById(id);
        if (record == null) return Result.error("求助记录不存在");
        record.setAnomalyFlag(1);
        record.setAnomalyDesc((String) params.get("desc"));
        sosRecordService.updateById(record);
        return Result.success("异常已上报");
    }
}
