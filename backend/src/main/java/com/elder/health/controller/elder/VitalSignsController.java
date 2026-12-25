package com.elder.health.controller.elder;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.security.UserPrincipal;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.dto.request.PageParam;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.HealthVitalSigns;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.HealthVitalSignsService;
import com.elder.health.service.impl.HealthMonitorService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/elder/vital-signs")
@RequiredArgsConstructor
public class VitalSignsController {

    private final HealthVitalSignsService healthVitalSignsService;
    private final ElderInfoService elderInfoService;
    private final HealthMonitorService healthMonitorService;

    private ElderInfo getCurrentElder() {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        ElderInfo elder = elderInfoService.findByUserId(principal.getUserId());
        if (elder == null) {
            throw new RuntimeException("未找到老人信息");
        }
        return elder;
    }

    @GetMapping("/latest/{type}")
    public Result<HealthVitalSigns> getLatest(@PathVariable String type) {
        ElderInfo elder = getCurrentElder();
        HealthVitalSigns record = healthVitalSignsService.findLatestByElderIdAndType(elder.getId(), type);
        return Result.success(record);
    }

    @GetMapping("/trend/{type}")
    public Result<List<HealthVitalSigns>> getTrend(@PathVariable String type,
                                                   @RequestParam(required = false, defaultValue = "7") Integer days) {
        ElderInfo elder = getCurrentElder();
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days);
        List<HealthVitalSigns> list = healthVitalSignsService.findTrend(elder.getId(), type, startDate, endDate);
        return Result.success(list);
    }

    @PostMapping
    public Result<Void> record(@RequestBody HealthVitalSigns vitalSigns) {
        ElderInfo elder = getCurrentElder();
        vitalSigns.setElderId(elder.getId());
        if (vitalSigns.getRecordedAt() == null) {
            vitalSigns.setRecordedAt(LocalDateTime.now());
        }
        healthVitalSignsService.save(vitalSigns);
        // 异常检测
        String type = vitalSigns.getType();
        if ("BP".equals(type)) healthMonitorService.checkBloodPressure(vitalSigns);
        else if ("GLU".equals(type)) healthMonitorService.checkBloodSugar(vitalSigns);
        else if ("HR".equals(type)) healthMonitorService.checkHeartRate(vitalSigns);
        return Result.success();
    }

    @GetMapping("/history")
    public Result<PageResult<HealthVitalSigns>> history(PageParam pageParam,
                                                        @RequestParam(required = false) String type) {
        ElderInfo elder = getCurrentElder();
        Page<HealthVitalSigns> page = new Page<>(pageParam.getPage(), pageParam.getPageSize());
        LambdaQueryWrapper<HealthVitalSigns> wrapper = new LambdaQueryWrapper<HealthVitalSigns>()
                .eq(HealthVitalSigns::getElderId, elder.getId())
                .orderByDesc(HealthVitalSigns::getRecordedAt);
        if (type != null && !type.isEmpty()) {
            // 健康类型转换
            String dbType = switch (type) {
                case "blood_pressure" -> "BP";
                case "blood_sugar" -> "GLU";
                case "heart_rate" -> "HR";
                default -> type.toUpperCase();
            };
            wrapper.eq(HealthVitalSigns::getType, dbType);
        }
        healthVitalSignsService.page(page, wrapper);
        return PageResult.success(
                page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}
