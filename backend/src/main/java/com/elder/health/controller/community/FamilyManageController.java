package com.elder.health.controller.community;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
@RequestMapping("/api/community/families")
@RequiredArgsConstructor
public class FamilyManageController {

    private final FamilyBindingService familyBindingService;
    private final CommunityAdminService communityAdminService;
    private final SysUserService sysUserService;
    private final ElderInfoService elderInfoService;
    private final SysRoleService sysRoleService;
    private final SysUserRoleService sysUserRoleService;
    private final SysCommunityService sysCommunityService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    private Long getCurrentCommunityId() {
        UserPrincipal user = getCurrentUser();
        CommunityAdmin admin = communityAdminService.lambdaQuery()
                .eq(CommunityAdmin::getUserId, user.getUserId()).one();
        return admin != null ? admin.getCommunityId() : null;
    }

    /**
     * 家属列表（本社区下所有有绑定关系的家属）
     */
    @GetMapping("/list")
    public Result<?> listFamilies(@RequestParam(defaultValue = "1") int page,
                                  @RequestParam(defaultValue = "10") int pageSize) {
        Long communityId = getCurrentCommunityId();
        if (communityId == null) return Result.error("未找到所属社区");

        // 查 FAMILY 角色ID
        SysRole familyRole = sysRoleService.lambdaQuery().eq(SysRole::getRoleCode, "FAMILY").one();
        if (familyRole == null) return PageResult.success(List.of(), 0, page, pageSize);

        // 查所有家属用户ID
        List<Long> familyUserIds = sysUserRoleService.lambdaQuery()
                .eq(SysUserRole::getRoleId, familyRole.getId())
                .list().stream().map(SysUserRole::getUserId).collect(Collectors.toList());
        if (familyUserIds.isEmpty()) return PageResult.success(List.of(), 0, page, pageSize);

        // 查本社区所有长者
        List<Long> communityUserIds = sysUserService.lambdaQuery()
                .eq(SysUser::getCommunityId, communityId)
                .list().stream().map(SysUser::getId).collect(Collectors.toList());
        List<Long> elderIds = communityUserIds.isEmpty() ? List.of()
                : elderInfoService.lambdaQuery().in(ElderInfo::getUserId, communityUserIds)
                .list().stream().map(ElderInfo::getId).collect(Collectors.toList());

        // 查有绑定本社区长者的家属绑定记录
        List<FamilyBinding> allBindings = elderIds.isEmpty() ? List.of()
                : familyBindingService.lambdaQuery()
                .in(FamilyBinding::getElderId, elderIds)
                .in(FamilyBinding::getFamilyUserId, familyUserIds)
                .orderByDesc(FamilyBinding::getCreatedAt)
                .list();

        // 按家属聚合
        Map<Long, List<FamilyBinding>> byFamily = allBindings.stream()
                .collect(Collectors.groupingBy(FamilyBinding::getFamilyUserId, LinkedHashMap::new, Collectors.toList()));

        // 补充有家属角色但尚无绑定记录的家属
        for (Long fid : familyUserIds) {
            if (!byFamily.containsKey(fid)) byFamily.put(fid, List.of());
        }

        List<Map<String, Object>> all = new ArrayList<>();
        for (Map.Entry<Long, List<FamilyBinding>> e : byFamily.entrySet()) {
            SysUser fu = sysUserService.getById(e.getKey());
            if (fu == null) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("familyUserId", e.getKey());
            m.put("realName", fu.getRealName());
            m.put("phone", fu.getPhone());
            m.put("gender", fu.getGender());
            m.put("status", fu.getStatus() != null && fu.getStatus() == 1 ? "启用" : "禁用");
            m.put("bindingCount", e.getValue().size());
            // 社区名称
            String communityName = "";
            if (fu.getCommunityId() != null) {
                SysCommunity sc = sysCommunityService.getById(fu.getCommunityId());
                communityName = sc != null ? sc.getCommunityName() : "";
            }
            m.put("communityName", communityName);
            List<Map<String, Object>> boundElders = new ArrayList<>();
            for (FamilyBinding b : e.getValue()) {
                ElderInfo ei = elderInfoService.getById(b.getElderId());
                SysUser eu = ei != null ? sysUserService.getById(ei.getUserId()) : null;
                Map<String, Object> em = new LinkedHashMap<>();
                em.put("bindingId", b.getId());
                em.put("elderId", b.getElderId());
                em.put("elderName", eu != null ? eu.getRealName() : "");
                em.put("elderPhone", eu != null ? eu.getPhone() : "");
                em.put("gender", eu != null ? eu.getGender() : 0);
                em.put("relation", b.getRelation());
                em.put("auditStatus", b.getAuditStatus());
                em.put("createdAt", b.getCreatedAt());
                boundElders.add(em);
            }
            m.put("boundElders", boundElders);
            all.add(m);
        }

        // 手动分页
        int total = all.size();
        int from = (page - 1) * pageSize;
        int to = Math.min(from + pageSize, total);
        return PageResult.success(from < total ? all.subList(from, to) : List.of(), total, page, pageSize);
    }

    /**
     * 审核列表（待审核的绑定申请）
     */
    @GetMapping("/pending")
    public Result<?> listPendingBindings(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "10") int pageSize) {
        UserPrincipal user = getCurrentUser();
        Long communityId = getCurrentCommunityId();

        LambdaQueryWrapper<FamilyBinding> wrapper = new LambdaQueryWrapper<FamilyBinding>()
                .orderByDesc(FamilyBinding::getCreatedAt);

        if (!user.isSuperAdmin() && communityId != null) {
            List<Long> familyUserIds = sysUserService.lambdaQuery()
                    .eq(SysUser::getCommunityId, communityId)
                    .list().stream().map(SysUser::getId).collect(Collectors.toList());
            if (familyUserIds.isEmpty()) return PageResult.success(List.of(), 0, page, pageSize);
            wrapper.in(FamilyBinding::getFamilyUserId, familyUserIds);
        }

        Page<FamilyBinding> bindingPage = familyBindingService.page(new Page<>(page, pageSize), wrapper);

        List<Map<String, Object>> result = new ArrayList<>();
        for (FamilyBinding b : bindingPage.getRecords()) {
            SysUser fu = sysUserService.getById(b.getFamilyUserId());
            ElderInfo ei = elderInfoService.getById(b.getElderId());
            SysUser eu = ei != null ? sysUserService.getById(ei.getUserId()) : null;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("bindingId", b.getId());
            m.put("familyUserId", b.getFamilyUserId());
            m.put("familyName", fu != null ? fu.getRealName() : "");
            m.put("familyPhone", fu != null ? fu.getPhone() : "");
            m.put("elderId", b.getElderId());
            m.put("elderName", eu != null ? eu.getRealName() : "");
            m.put("elderPhone", eu != null ? eu.getPhone() : "");
            m.put("relation", b.getRelation());
            m.put("auditStatus", b.getAuditStatus());
            m.put("createdAt", b.getCreatedAt());
            result.add(m);
        }
        return PageResult.success(result, bindingPage.getTotal(), page, pageSize);
    }

    /**
     * 启用/禁用家属账号
     */
    @PutMapping("/user/{userId}/status")
    public Result<Void> toggleFamilyStatus(@PathVariable Long userId, @RequestBody Map<String, String> params) {
        SysUser user = sysUserService.getById(userId);
        if (user == null) return Result.error("用户不存在");
        String status = params.get("status");
        user.setStatus("enable".equals(status) || "启用".equals(status) ? 1 : 0);
        sysUserService.updateById(user);
        return Result.success("操作成功");
    }

    /**
     * 编辑家属信息
     */
    @PutMapping("/user/{userId}")
    public Result<Void> updateFamilyUser(@PathVariable Long userId, @RequestBody Map<String, Object> params) {
        SysUser user = sysUserService.getById(userId);
        if (user == null) return Result.error("用户不存在");
        if (params.containsKey("phone")) {
            String newPhone = (String) params.get("phone");
            if (!newPhone.equals(user.getPhone())) {
                SysUser exist = sysUserService.findByPhone(newPhone);
                if (exist != null && !exist.getId().equals(userId)) {
                    return Result.error("该手机号已被其他用户使用");
                }
                user.setPhone(newPhone);
            }
        }
        if (params.containsKey("realName")) user.setRealName((String) params.get("realName"));
        sysUserService.updateById(user);
        return Result.success("更新成功");
    }

    /**
     * 审核通过
     */
    @PostMapping("/{bindingId}/approve")
    public Result<Void> approveBinding(@PathVariable Long bindingId) {
        UserPrincipal user = getCurrentUser();
        FamilyBinding binding = familyBindingService.getById(bindingId);
        if (binding == null) return Result.error("绑定记录不存在");

        binding.setAuditStatus("APPROVED");
        binding.setAuditorId(user.getUserId());
        binding.setAuditedAt(LocalDateTime.now());
        familyBindingService.updateById(binding);
        return Result.success("已审核通过");
    }

    /**
     * 审核驳回
     */
    @PostMapping("/{bindingId}/reject")
    public Result<Void> rejectBinding(@PathVariable Long bindingId,
                                      @RequestParam(required = false) String reason) {
        UserPrincipal user = getCurrentUser();
        FamilyBinding binding = familyBindingService.getById(bindingId);
        if (binding == null) return Result.error("绑定记录不存在");

        binding.setAuditStatus("REJECTED");
        binding.setAuditComment(reason);
        binding.setAuditorId(user.getUserId());
        binding.setAuditedAt(LocalDateTime.now());
        familyBindingService.updateById(binding);
        return Result.success("已驳回");
    }
}
