package com.elder.health.controller.common;

import com.elder.health.common.exception.BusinessException;
import com.elder.health.common.result.Result;
import com.elder.health.common.utils.JwtUtil;
import com.elder.health.dto.request.LoginRequest;
import com.elder.health.dto.request.RegisterRequest;
import com.elder.health.dto.response.LoginResponse;
import com.elder.health.dto.response.UserInfoResponse;
import com.elder.health.entity.CommunityAdmin;
import com.elder.health.entity.SysCommunity;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.SysRole;
import com.elder.health.entity.SysUser;
import com.elder.health.entity.SysUserRole;
import com.elder.health.entity.VolunteerInfo;
import com.elder.health.security.CurrentUser;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.CommunityAdminService;
import com.elder.health.service.SysCommunityService;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.SysRoleService;
import com.elder.health.service.SysUserRoleService;
import com.elder.health.service.SysUserService;
import com.elder.health.service.VolunteerInfoService;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/common/auth")
@RequiredArgsConstructor
public class AuthController {

    private final PasswordEncoder passwordEncoder;
    private final SysUserService sysUserService;
    private final SysRoleService sysRoleService;
    private final SysUserRoleService sysUserRoleService;
    private final ElderInfoService elderInfoService;
    private final VolunteerInfoService volunteerInfoService;
    private final JwtUtil jwtUtil;
    private final CommunityAdminService communityAdminService;
    private final SysCommunityService sysCommunityService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        if (!StringUtils.hasText(request.getPhone()) || !StringUtils.hasText(request.getPassword())) {
            return Result.error("手机号和密码不能为空");
        }

        SysUser user = sysUserService.findByPhone(request.getPhone());
        if (user == null) {
            return Result.error("用户不存在");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            return Result.error("密码错误");
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            return Result.error("账号已被禁用");
        }
        String roleCode = findRoleCode(user.getId());

        if (passwordEncoder.upgradeEncoding(user.getPassword())) {
            String upgraded = passwordEncoder.encode(request.getPassword());
            // 带旧摘要条件更新，避免覆盖并发的密码重置。
            sysUserService.lambdaUpdate()
                    .eq(SysUser::getId, user.getId())
                    .eq(SysUser::getPassword, user.getPassword())
                    .set(SysUser::getPassword, upgraded).update();
        }

        String token = jwtUtil.generateToken(user.getId(), user.getPhone(), roleCode);

        LoginResponse.User profile = new LoginResponse.User(
                user.getId(), user.getPhone(), user.getRealName(), List.of(roleCode), user.getCommunityId());
        return Result.success(new LoginResponse(token, profile));
    }

    @PostMapping("/register")
    @Transactional
    public Result<Void> register(@RequestBody RegisterRequest request) {
        if (!StringUtils.hasText(request.getPhone()) || !StringUtils.hasText(request.getPassword())) {
            return Result.error("手机号和密码不能为空");
        }

        String roleCode = request.getRoleCode();
        if (roleCode == null || !Set.of("ELDER", "FAMILY", "VOLUNTEER").contains(roleCode)) {
            return Result.error(403, "该角色不允许公开注册");
        }
        if (request.getPassword().length() < 6) {
            return Result.error(400, "密码至少6位");
        }
        SysRole role = sysRoleService.lambdaQuery().eq(SysRole::getRoleCode, roleCode).one();
        if (role == null) {
            return Result.error(400, "注册角色尚未配置");
        }

        SysUser existingUser = sysUserService.findByPhone(request.getPhone());
        if (existingUser != null) {
            return Result.error("该手机号已注册");
        }

        SysUser user = new SysUser();
        user.setPhone(request.getPhone());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setStatus(1);
        user.setCommunityId(request.getCommunityId());
        if (!sysUserService.save(user)) {
            throw new BusinessException("保存注册账号失败");
        }
        SysUserRole userRole = new SysUserRole();
        userRole.setUserId(user.getId());
        userRole.setRoleId(role.getId());
        userRole.setCreatedAt(LocalDateTime.now());
        if (!sysUserRoleService.save(userRole)) {
            throw new BusinessException("保存账号角色失败");
        }
        if ("ELDER".equals(roleCode)) {
            ElderInfo elder = new ElderInfo();
            elder.setUserId(user.getId());
            elder.setCreatedAt(LocalDateTime.now());
            if (!elderInfoService.save(elder)) {
                throw new BusinessException("保存长者资料失败");
            }
        } else if ("VOLUNTEER".equals(roleCode)) {
            VolunteerInfo volunteer = new VolunteerInfo();
            volunteer.setUserId(user.getId());
            volunteer.setCommunityId(request.getCommunityId());
            volunteer.setRealName(request.getRealName());
            volunteer.setAuthStatus("UNVERIFIED");
            volunteer.setCreatedAt(LocalDateTime.now());
            if (!volunteerInfoService.save(volunteer)) {
                throw new BusinessException("保存志愿者资料失败");
            }
        }

        return Result.success("注册成功");
    }

    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@RequestBody Map<String, String> params) {
        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");

        if (!StringUtils.hasText(oldPassword) || !StringUtils.hasText(newPassword)) {
            return Result.error("参数不能为空");
        }
        UserPrincipal principal;
        try {
            principal = CurrentUser.require();
        } catch (Exception e) {
            return Result.error("未登录");
        }

        SysUser user = sysUserService.getById(principal.getUserId());
        if (user == null) {
            return Result.error("用户不存在");
        }

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            return Result.error("原密码错误");
        }

        if (oldPassword.equals(newPassword)) {
            return Result.error("新密码不能与旧密码相同");
        }

        if (newPassword.length() < 6) {
            return Result.error("新密码至少6位");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        sysUserService.updateById(user);

        return Result.success("密码重置成功");
    }

    @PostMapping("/update-phone")
    public Result<Void> updatePhone(@RequestBody Map<String, String> params) {
        String newPhone = params.get("newPhone");

        if (!StringUtils.hasText(newPhone)) {
            return Result.error("新手机号不能为空");
        }
        newPhone = newPhone.trim();
        if (!newPhone.matches("1[3-9]\\d{9}")) {
            return Result.error("请输入有效的11位手机号");
        }

        UserPrincipal principal = CurrentUser.require();

        SysUser user = sysUserService.getById(principal.getUserId());
        if (user == null) {
            return Result.error("用户不存在");
        }
        if (newPhone.equals(user.getPhone())) {
            return Result.error("新手机号与当前手机号相同");
        }
        SysUser existing = sysUserService.findByPhone(newPhone);
        if (existing != null) {
            return Result.error("该手机号已被使用");
        }
        user.setNewPhone(newPhone);
        user.setPhoneAuditStatus(1);
        sysUserService.updateById(user);

        return Result.success("换绑申请已提交，等待审核");
    }

    @GetMapping("/user-info")
    public Result<UserInfoResponse> userInfo() {
        UserPrincipal principal = CurrentUser.require();

        SysUser user = sysUserService.getById(principal.getUserId());
        if (user == null) {
            return Result.error("用户不存在");
        }

        String roleCode = findRoleCode(user.getId());

        UserInfoResponse response = new UserInfoResponse();
        response.setId(user.getId());
        response.setPhone(user.getPhone());
        response.setRealName(user.getRealName());
        response.setAvatar(user.getAvatar());
        response.setGender(user.getGender());
        response.setRoles(List.of(roleCode));
        Long cid = user.getCommunityId();
        if (cid == null) {
            CommunityAdmin ca = communityAdminService.lambdaQuery()
                    .eq(CommunityAdmin::getUserId, user.getId()).one();
            cid = ca != null ? ca.getCommunityId() : null;
        }
        response.setCommunityId(cid);
        response.setStatus(user.getStatus());
        SysCommunity community = cid == null ? null : sysCommunityService.getById(cid);
        response.setCommunityName(community == null ? null : community.getCommunityName());

        return Result.success(response);
    }

    @PostMapping("/update-avatar")
    public Result<Void> updateAvatar(@RequestBody Map<String, String> params) {
        String avatarUrl = params.get("avatarUrl");
        if (!StringUtils.hasText(avatarUrl)) {
            return Result.error("头像URL不能为空");
        }

        UserPrincipal principal = CurrentUser.require();

        SysUser user = sysUserService.getById(principal.getUserId());
        if (user == null) {
            return Result.error("用户不存在");
        }

        user.setAvatar(avatarUrl);
        sysUserService.updateById(user);
        return Result.success("头像更新成功");
    }

    private String findRoleCode(Long userId) {
        SysUserRole userRole = sysUserRoleService.lambdaQuery()
                .eq(SysUserRole::getUserId, userId).one();
        if (userRole == null) {
            return "";
        }
        SysRole role = sysRoleService.getById(userRole.getRoleId());
        return role != null ? role.getRoleCode() : "";
    }
}
