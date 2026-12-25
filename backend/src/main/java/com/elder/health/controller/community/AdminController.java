package com.elder.health.controller.community;

import com.elder.health.common.result.Result;
import com.elder.health.common.exception.BusinessException;
import com.elder.health.entity.CommunityAdmin;
import com.elder.health.entity.SysCommunity;
import com.elder.health.entity.SysRole;
import com.elder.health.entity.SysUser;
import com.elder.health.entity.SysUserRole;
import com.elder.health.service.CommunityAdminService;
import com.elder.health.service.SysCommunityService;
import com.elder.health.service.SysRoleService;
import com.elder.health.service.SysUserRoleService;
import com.elder.health.service.SysUserService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/community/admins")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminController {

    private final PasswordEncoder passwordEncoder;
    private final SysUserService sysUserService;
    private final SysRoleService sysRoleService;
    private final SysUserRoleService sysUserRoleService;
    private final CommunityAdminService communityAdminService;
    private final SysCommunityService sysCommunityService;

    @GetMapping
    public Result<List<Map<String, Object>>> listAdmins() {
        // 查询分配了社区管理员角色的用户
        SysRole role = sysRoleService.lambdaQuery().eq(SysRole::getRoleCode, "COMMUNITY_ADMIN").one();
        if (role == null) {
            return Result.success(List.of());
        }

        List<SysUserRole> userRoles = sysUserRoleService.lambdaQuery()
                .eq(SysUserRole::getRoleId, role.getId()).list();
        Set<Long> userIds = userRoles.stream().map(SysUserRole::getUserId).collect(Collectors.toSet());

        List<Map<String, Object>> result = new ArrayList<>();
        for (Long uid : userIds) {
            SysUser user = sysUserService.getById(uid);
            if (user == null) {
                continue;
            }

            CommunityAdmin ca = communityAdminService.lambdaQuery()
                    .eq(CommunityAdmin::getUserId, uid).one();

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", uid);
            m.put("realName", user.getRealName());
            m.put("phone", user.getPhone());
            m.put("status", user.getStatus() != null && user.getStatus() == 1 ? "active" : "disabled");
            m.put("communityId", ca != null ? ca.getCommunityId() : null);
            m.put("communityName", ca != null ? Optional.ofNullable(sysCommunityService.getById(ca.getCommunityId()))
                    .map(SysCommunity::getCommunityName).orElse("") : "");
            m.put("lastLoginAt", user.getLastLoginAt());
            result.add(m);
        }
        return Result.success(result);
    }

    @PostMapping
    @Transactional
    public Result<Void> createAdmin(@RequestBody Map<String, Object> params) {
        String phone = (String) params.get("phone");
        String realName = (String) params.get("realName");
        Long communityId;
        try {
            communityId = params.get("communityId") == null ? null
                    : Long.valueOf(params.get("communityId").toString());
        } catch (NumberFormatException e) {
            return Result.error(400, "社区编号格式错误");
        }

        if (phone == null || phone.isEmpty()) {
            return Result.error("手机号不能为空");
        }
        String phonePattern = "^1[3-9]\\d{9}$";
        if (!phone.matches(phonePattern)) {
            return Result.error("手机号格式错误，请输入11位有效手机号");
        }
        if (sysUserService.findByPhone(phone) != null) {
            return Result.error("该手机号已注册");
        }
        SysCommunity community = communityId == null ? null : sysCommunityService.getById(communityId);
        if (community == null || !Integer.valueOf(1).equals(community.getStatus())) {
            return Result.error(400, "请选择已启用的社区");
        }
        SysRole role = sysRoleService.lambdaQuery().eq(SysRole::getRoleCode, "COMMUNITY_ADMIN").one();
        if (role == null) return Result.error(400, "社区管理员角色尚未配置");

        SysUser user = new SysUser();
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode("123456")); // 默认密码
        user.setRealName(realName);
        user.setStatus(1);
        user.setCommunityId(communityId);
        if (!sysUserService.save(user)) throw new BusinessException("保存管理员账号失败");

        SysUserRole ur = new SysUserRole();
        ur.setUserId(user.getId());
        ur.setRoleId(role.getId());
        if (!sysUserRoleService.save(ur)) throw new BusinessException("保存管理员角色失败");

        CommunityAdmin ca = new CommunityAdmin();
        ca.setUserId(user.getId());
        ca.setCommunityId(communityId);
        ca.setAdminType("ADMIN");
        ca.setStatus(1);
        if (!communityAdminService.save(ca)) throw new BusinessException("保存管理员社区关系失败");

        return Result.success("管理员创建成功");
    }

    @PutMapping("/{id}/status")
    public Result<Void> toggleStatus(@PathVariable Long id, @RequestBody Map<String, String> params) {
        SysUser user = sysUserService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        String status = params.get("status");
        user.setStatus("active".equals(status) ? 1 : 0);
        sysUserService.updateById(user);
        return Result.success("操作成功");
    }

    @PutMapping("/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        SysUser user = sysUserService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        user.setPassword(passwordEncoder.encode("123456"));
        sysUserService.updateById(user);
        return Result.success("密码已重置为 123456");
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteAdmin(@PathVariable Long id) {
        SysUser user = sysUserService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 检查该管理员所属社区的管理员数量
        CommunityAdmin ca = communityAdminService.getOne(
                new LambdaQueryWrapper<CommunityAdmin>().eq(CommunityAdmin::getUserId, id));
        if (ca != null) {
            long adminCount = communityAdminService.lambdaQuery()
                    .eq(CommunityAdmin::getCommunityId, ca.getCommunityId()).count();
            if (adminCount <= 1) {
                return Result.error("该社区至少需要一名管理员，无法删除");
            }
        }

        communityAdminService.remove(new LambdaQueryWrapper<CommunityAdmin>()
                .eq(CommunityAdmin::getUserId, id));
        sysUserRoleService.remove(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, id));

        user.setStatus(0);
        sysUserService.updateById(user);
        return Result.success("已禁用");
    }
}
