package com.elder.health.controller.family;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/family/dashboard")
@RequiredArgsConstructor
public class FamilyDashboardController {

    private final FamilyBindingService familyBindingService;
    private final HealthVitalSignsService healthVitalSignsService;
    private final HealthMedicationService healthMedicationService;
    private final HealthSleepService healthSleepService;
    private final HealthActivityService healthActivityService;
    private final AlertRecordService alertRecordService;
    private final ElderInfoService elderInfoService;
    private final SysUserService sysUserService;
    private final SysCommunityService sysCommunityService;
    private final SosRequestService sosRequestService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /**
     * 获取长者基础信息
     */
    @GetMapping("/elder/{elderId}")
    public Result<Map<String, Object>> getElderInfo(@PathVariable Long elderId) {
        ElderInfo ei = elderInfoService.getById(elderId);
        if (ei == null) return Result.error("长者不存在");
        SysUser eu = sysUserService.getById(ei.getUserId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", elderId);
        m.put("name", eu != null ? eu.getRealName() : "");
        m.put("avatar", eu != null ? eu.getAvatar() : null);
        m.put("age", eu != null && eu.getBirthday() != null
                ? LocalDate.now().getYear() - eu.getBirthday().getYear() : null);
        m.put("gender", eu != null ? (eu.getGender() == 1 ? "MALE" : "FEMALE") : "");
        m.put("phone", eu != null ? eu.getPhone() : "");
        String communityName = "";
        if (eu != null && eu.getCommunityId() != null) {
            SysCommunity sc = sysCommunityService.getById(eu.getCommunityId());
            communityName = sc != null ? sc.getCommunityName() : "";
        }
        m.put("community", communityName);
        m.put("riskLevel", "LOW");
        m.put("address", ei.getAddress());
        return Result.success(m);
    }

    /**
     * 获取长者最近健康数据
     */
    @GetMapping("/elder/{elderId}/vitals")
    public Result<List<HealthVitalSigns>> getLatestVitals(@PathVariable Long elderId) {
        List<HealthVitalSigns> vitals = new ArrayList<>();
        for (String t : List.of("HR", "BP", "GLU")) {
            HealthVitalSigns v = healthVitalSignsService.findLatestByElderIdAndType(elderId, t);
            if (v != null) vitals.add(v);
        }
        return Result.success(vitals);
    }

    /**
     * 获取用药情况
     */
    @GetMapping("/elder/{elderId}/medication-compliance")
    public Result<Map<String, Object>> getMedicationCompliance(@PathVariable Long elderId) {
        Map<String, Object> compliance = healthMedicationService.getComplianceStats(elderId);
        return Result.success(compliance);
    }

    /** 家属为审核通过的绑定长者发起社区求助。 */
    @PostMapping("/sos")
    public Result<Void> triggerSos(@RequestBody SosRecord request) {
        UserPrincipal user = getCurrentUser();
        Long elderId = request.getElderId();
        if (elderId == null) return Result.error("未指定长者");
        long count = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, user.getUserId())
                .eq(FamilyBinding::getElderId, elderId)
                .eq(FamilyBinding::getAuditStatus, "APPROVED").count();
        if (count == 0) return Result.error(403, "只能为已审核绑定的长者求助");
        ElderInfo elder = elderInfoService.getById(elderId);
        if (elder == null) return Result.error("长者不存在");
        sosRequestService.submit(request, elder, user.getUserId(), "FAMILY");
        return Result.success("求助已提交社区，请保持电话畅通");
    }

    @GetMapping("/elder/{elderId}/sleep-latest")
    public Result<HealthSleep> getLatestSleep(@PathVariable Long elderId) {
        HealthSleep s = healthSleepService.lambdaQuery()
                .eq(HealthSleep::getElderId, elderId)
                .orderByDesc(HealthSleep::getSleepDate)
                .last("LIMIT 1").one();
        return Result.success(s);
    }

    @GetMapping("/elder/{elderId}/sleep-history")
    public Result<?> getSleepHistory(@PathVariable Long elderId,
                                     @RequestParam(defaultValue = "1") int page,
                                     @RequestParam(defaultValue = "10") int pageSize) {
        Page<HealthSleep> hp = healthSleepService.lambdaQuery()
                .eq(HealthSleep::getElderId, elderId)
                .orderByDesc(HealthSleep::getSleepDate)
                .page(new Page<>(page, pageSize));
        return PageResult.success(hp.getRecords(), hp.getTotal(), page, pageSize);
    }

    @GetMapping("/elder/{elderId}/activity-history")
    public Result<?> getActivityHistory(@PathVariable Long elderId,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int pageSize) {
        Page<HealthActivity> hp = healthActivityService.lambdaQuery()
                .eq(HealthActivity::getElderId, elderId)
                .orderByDesc(HealthActivity::getActivityDate)
                .page(new Page<>(page, pageSize));
        return PageResult.success(hp.getRecords(), hp.getTotal(), page, pageSize);
    }

    @GetMapping("/elder/{elderId}/activity-latest")
    public Result<HealthActivity> getLatestActivity(@PathVariable Long elderId) {
        HealthActivity a = healthActivityService.lambdaQuery()
                .eq(HealthActivity::getElderId, elderId)
                .orderByDesc(HealthActivity::getActivityDate)
                .last("LIMIT 1").one();
        return Result.success(a);
    }

    @GetMapping("/elder/{elderId}/vitals-history")
    public Result<?> getVitalsHistory(@PathVariable Long elderId,
                                      @RequestParam String type,
                                      @RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "10") int pageSize) {
        Page<HealthVitalSigns> hp = healthVitalSignsService.lambdaQuery()
                .eq(HealthVitalSigns::getElderId, elderId)
                .eq(HealthVitalSigns::getType, type)
                .orderByDesc(HealthVitalSigns::getRecordedAt)
                .page(new Page<>(page, pageSize));
        return PageResult.success(hp.getRecords(), hp.getTotal(), page, pageSize);
    }

    @GetMapping("/elder/{elderId}/trends")
    public Result<Map<String, Object>> getHealthTrends(
            @PathVariable Long elderId,
            @RequestParam(required = false, defaultValue = "7") int days) {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days);

        Map<String, Object> result = new LinkedHashMap<>();
        String[] types = {"BP", "GLU", "HR"};
        for (String t : types) {
            List<HealthVitalSigns> trends = healthVitalSignsService.findTrend(elderId, t, startDate, endDate);
            result.put(t, trends);
        }
        // 睡眠
        List<HealthSleep> sleepTrend = healthSleepService.lambdaQuery()
                .eq(HealthSleep::getElderId, elderId)
                .ge(HealthSleep::getSleepDate, startDate)
                .le(HealthSleep::getSleepDate, endDate)
                .orderByDesc(HealthSleep::getSleepDate).list();
        result.put("SLEEP", sleepTrend);
        // 活动
        List<HealthActivity> actTrend = healthActivityService.lambdaQuery()
                .eq(HealthActivity::getElderId, elderId)
                .ge(HealthActivity::getActivityDate, startDate)
                .le(HealthActivity::getActivityDate, endDate)
                .orderByDesc(HealthActivity::getActivityDate).list();
        result.put("ACTIVITY", actTrend);
        return Result.success(result);
    }

    /**
     * 获取当前用户绑定的长者
     */
    @GetMapping("/elders")
    public Result<List<Map<String, Object>>> getBoundElders() {
        UserPrincipal user = getCurrentUser();
        List<FamilyBinding> bindings = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, user.getUserId())
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .list();

        List<Map<String, Object>> result = bindings.stream().map(b -> {
            ElderInfo ei = elderInfoService.getById(b.getElderId());
            SysUser eu = ei != null ? sysUserService.getById(ei.getUserId()) : null;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.getElderId());  // 长者ID
            m.put("bindingId", b.getId());
            m.put("name", eu != null ? eu.getRealName() : "");
            m.put("relation", b.getRelation() != null ? b.getRelation() : "家属");
            m.put("auditStatus", b.getAuditStatus());
            return m;
        }).collect(Collectors.toList());

        return Result.success(result);
    }
}
