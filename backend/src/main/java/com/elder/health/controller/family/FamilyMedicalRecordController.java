package com.elder.health.controller.family;

import com.elder.health.common.result.Result;
import com.elder.health.entity.FamilyBinding;
import com.elder.health.entity.MedicalRecord;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.FamilyBindingService;
import com.elder.health.service.MedicalRecordService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 家属端病历档案：只读查看已绑定长者的病历/体检报告（长者端上传后同步可见）。
 */
@RestController
@RequestMapping("/api/family/medical-records")
@RequiredArgsConstructor
public class FamilyMedicalRecordController {

    private final MedicalRecordService medicalRecordService;
    private final FamilyBindingService familyBindingService;

    @GetMapping
    public Result<List<MedicalRecord>> list(@RequestParam(required = false) Long elderId) {
        UserPrincipal user = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        List<FamilyBinding> bindings = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, user.getUserId())
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .list();
        if (bindings.isEmpty()) {
            return Result.success(List.of());
        }
        List<Long> elderIds = bindings.stream()
                .map(FamilyBinding::getElderId).distinct().collect(Collectors.toList());
        var query = medicalRecordService.lambdaQuery()
                .in(MedicalRecord::getElderId, elderIds)
                .orderByDesc(MedicalRecord::getCreatedAt);
        if (elderId != null) {
            query.eq(MedicalRecord::getElderId, elderId);
        }
        return Result.success(query.list());
    }
}
