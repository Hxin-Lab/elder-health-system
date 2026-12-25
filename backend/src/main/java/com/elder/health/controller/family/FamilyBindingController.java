package com.elder.health.controller.family;

import com.elder.health.common.result.Result;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/family/bindings")
@RequiredArgsConstructor
public class FamilyBindingController {

    private final FamilyBindingService familyBindingService;
    private final ElderInfoService elderInfoService;
    private final SysUserService sysUserService;
    private final SysCommunityService sysCommunityService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    /**
     * 申请绑定长者
     */
    @PostMapping("/apply")
    public Result<FamilyBinding> applyBinding(@RequestBody FamilyBinding binding) {
        UserPrincipal user = getCurrentUser();
        // 长者已被其他人绑定通过→不可申请
        long approvedByOther = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getElderId, binding.getElderId())
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .ne(FamilyBinding::getFamilyUserId, user.getUserId())
                .count();
        if (approvedByOther > 0) return Result.error("该长者已被其他家属绑定");

        // 长者已有待审核的申请→不可申请
        long pendingByOther = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getElderId, binding.getElderId())
                .eq(FamilyBinding::getAuditStatus, "PENDING")
                .ne(FamilyBinding::getFamilyUserId, user.getUserId())
                .count();
        if (pendingByOther > 0) return Result.error("该长者已有待审核的绑定申请");

        // 查自己的历史记录
        FamilyBinding old = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, user.getUserId())
                .eq(FamilyBinding::getElderId, binding.getElderId())
                .one();

        if (old != null) {
            if ("APPROVED".equals(old.getAuditStatus()) || "PENDING".equals(old.getAuditStatus())) {
                return Result.error("您已申请过绑定该长者，请勿重复申请");
            }
            // REJECTED或已解绑→更新为重新申请
            old.setAuditStatus("PENDING");
            old.setRelation(binding.getRelation());
            old.setCreatedAt(LocalDateTime.now());
            familyBindingService.updateById(old);
            return Result.success("绑定申请已重新提交", old);
        }

        binding.setFamilyUserId(user.getUserId());
        binding.setAuditStatus("PENDING");
        binding.setCreatedAt(LocalDateTime.now());
        familyBindingService.save(binding);
        return Result.success("绑定申请已提交", binding);
    }

    /**
     * 获取所有绑定信息
     */
    @GetMapping("/list")
    public Result<List<Map<String, Object>>> listBindings() {
        UserPrincipal user = getCurrentUser();
        List<FamilyBinding> bindings = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, user.getUserId())
                .orderByDesc(FamilyBinding::getCreatedAt)
                .list();

        List<Map<String, Object>> result = bindings.stream().map(b -> {
            ElderInfo ei = elderInfoService.getById(b.getElderId());
            SysUser eu = ei != null ? sysUserService.getById(ei.getUserId()) : null;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", b.getId());
            m.put("elderId", b.getElderId());
            m.put("elderName", eu != null ? eu.getRealName() : "");
            m.put("elderAge", eu != null && eu.getBirthday() != null
                    ? LocalDate.now().getYear() - eu.getBirthday().getYear() : null);
            m.put("elderGender", eu != null ? (eu.getGender() == 1 ? "MALE" : "FEMALE") : "");
            m.put("elderAvatar", eu != null ? eu.getAvatar() : null);
            m.put("relation", b.getRelation());
            m.put("status", b.getAuditStatus());
            m.put("appliedAt", b.getCreatedAt());
            return m;
        }).collect(Collectors.toList());

        return Result.success(result);
    }

    /**
     * 搜索长者（按姓名、身份证号或手机号）
     */
    @PostMapping("/search")
    public Result<List<Map<String, Object>>> searchElders(@RequestBody Map<String, String> params) {
        String keyword = params.get("keyword");
        if (keyword == null || keyword.isBlank()) return Result.success(List.of());

        keyword = keyword.trim();
        // 身份证号精确匹配，保留原有姓名和手机号搜索。
        List<Long> idCardUserIds = elderInfoService.lambdaQuery()
                .eq(ElderInfo::getIdCard, keyword)
                .list().stream().map(ElderInfo::getUserId).collect(Collectors.toList());
        List<SysUser> users = sysUserService.lambdaQuery()
                .like(SysUser::getRealName, keyword)
                .or().like(SysUser::getPhone, keyword)
                .or(!idCardUserIds.isEmpty())
                .in(!idCardUserIds.isEmpty(), SysUser::getId, idCardUserIds)
                .list();

        List<Map<String, Object>> result = new ArrayList<>();
        for (SysUser u : users) {
            // 只查角色为 ELDER 的用户
            ElderInfo ei = elderInfoService.findByUserId(u.getId());
            if (ei == null) continue;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", ei.getId());
            m.put("userId", u.getId());
            m.put("name", u.getRealName());
            m.put("phone", u.getPhone());
            m.put("gender", u.getGender() == 1 ? "MALE" : "FEMALE");
            String communityName = "";
            if (u.getCommunityId() != null) {
                SysCommunity sc = sysCommunityService.getById(u.getCommunityId());
                communityName = sc != null ? sc.getCommunityName() : "";
            }
            m.put("community", communityName);
            result.add(m);
        }
        return Result.success(result);
    }

    /**
     * Request unbind
     */
    @PutMapping("/{id}/cancel")
    public Result<Void> cancelApplication(@PathVariable Long id) {
        FamilyBinding binding = familyBindingService.getById(id);
        if (binding == null) return Result.error(404, "绑定申请不存在");
        Long familyId = getCurrentUser().getUserId();
        if (!Objects.equals(binding.getFamilyUserId(), familyId)) return Result.forbidden("不能取消其他家属的申请");
        if (!"PENDING".equals(binding.getAuditStatus())) return Result.error(409, "只能取消待审核的申请");
        boolean cancelled = familyBindingService.update(new LambdaUpdateWrapper<FamilyBinding>()
                .eq(FamilyBinding::getId, id).eq(FamilyBinding::getFamilyUserId, familyId)
                .eq(FamilyBinding::getAuditStatus, "PENDING")
                .set(FamilyBinding::getAuditStatus, "CANCELLED")
                .set(FamilyBinding::getUpdatedAt, LocalDateTime.now()));
        return cancelled ? Result.success("绑定申请已取消") : Result.error(409, "申请状态已变更，请刷新后重试");
    }

    @PostMapping("/{id}/unbind")
    public Result<Void> requestUnbind(@PathVariable Long id,
                                      @RequestBody(required = false) Map<String, String> params) {
        FamilyBinding binding = familyBindingService.getById(id);
        if (binding == null) {
            return Result.error("绑定记录不存在");
        }
        Long familyId = getCurrentUser().getUserId();
        if (!Objects.equals(binding.getFamilyUserId(), familyId)) return Result.forbidden("不能解除其他家属的绑定");
        if (!"APPROVED".equals(binding.getAuditStatus())) return Result.error(409, "只能解除已通过审核的绑定");
        LambdaUpdateWrapper<FamilyBinding> update = new LambdaUpdateWrapper<FamilyBinding>()
                .eq(FamilyBinding::getId, id).eq(FamilyBinding::getFamilyUserId, familyId)
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .set(FamilyBinding::getAuditStatus, "UNBIND_REQUESTED")
                .set(FamilyBinding::getUpdatedAt, LocalDateTime.now());
        if (params != null && params.containsKey("reason")) {
            update.set(FamilyBinding::getUnboundReason, params.get("reason"));
        }
        return familyBindingService.update(update) ? Result.success("已解除绑定") : Result.error(409, "绑定状态已变更，请刷新后重试");
    }
}
