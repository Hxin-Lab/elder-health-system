package com.elder.health.controller.community;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.dto.response.VolunteerResponse;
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
@RequestMapping("/api/community/volunteers")
@RequiredArgsConstructor
public class VolunteerManageController {

    private final VolunteerInfoService volunteerInfoService;
    private final CommunityAdminService communityAdminService;
    private final SysUserService sysUserService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    private Long getCurrentCommunityId() {
        UserPrincipal user = getCurrentUser();
        LambdaQueryWrapper<CommunityAdmin> wrapper = new LambdaQueryWrapper<CommunityAdmin>()
                .eq(CommunityAdmin::getUserId, user.getUserId());
        CommunityAdmin admin = communityAdminService.getOne(wrapper);
        return admin != null ? admin.getCommunityId() : null;
    }

    /**
     * 分页获取社区志愿者信息
     */
    @GetMapping("/list")
    public Result<PageResult<VolunteerResponse>> listVolunteers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String authStatus,
            @RequestParam(required = false) String name, @RequestParam(required = false) String phone) {

        Result<PageResult<VolunteerResponse>> result = volunteerInfoService.listVolunteers(page,pageSize,authStatus, name, phone);
        return result;
    }

    /**
     * 志愿者认证审核
     */
    @GetMapping("/certification")
    public Result<Map<String, Object>> getCertification() {
        UserPrincipal currentUser = getCurrentUser();
        VolunteerInfo v = volunteerInfoService.findByUserId(currentUser.getUserId());
        if (v == null) return Result.error("志愿者信息不存在");
        SysUser u = sysUserService.getById(currentUser.getUserId());

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("realName", u != null ? u.getRealName() : v.getRealName());
        m.put("idCard", v.getIdCard());
        m.put("gender", u != null ? u.getGender() : 0);
        m.put("birthday", u != null ? u.getBirthday() : null);
        m.put("emergencyContact", v.getEmergencyContact());
        m.put("emergencyPhone", v.getEmergencyPhone());
        m.put("skillTags", v.getSkillTags());
        return Result.success(m);
    }

    @PutMapping("/certification")
    public Result<Void> updateCertification(@RequestBody Map<String, Object> params) {
        UserPrincipal currentUser = getCurrentUser();
        VolunteerInfo v = volunteerInfoService.findByUserId(currentUser.getUserId());
        if (v == null) return Result.error("志愿者信息不存在");

        SysUser user = sysUserService.getById(currentUser.getUserId());
        if (user == null) return Result.error("用户不存在");

        if (params.containsKey("realName")) user.setRealName((String) params.get("realName"));
        if (params.containsKey("gender")) user.setGender(Integer.valueOf(params.get("gender").toString()));
        if (params.containsKey("birthday")) user.setBirthday(java.time.LocalDate.parse(params.get("birthday").toString()));
        sysUserService.updateById(user);

        if (params.containsKey("idCard")) v.setIdCard((String) params.get("idCard"));
        if (params.containsKey("emergencyContact")) v.setEmergencyContact((String) params.get("emergencyContact"));
        if (params.containsKey("emergencyPhone")) v.setEmergencyPhone((String) params.get("emergencyPhone"));
        if (params.containsKey("skillTags")) v.setSkillTags((String) params.get("skillTags"));
        volunteerInfoService.updateById(v);

        return Result.success("认证信息已更新");
    }

    @PutMapping("/{id}/review")
    public Result<Void> reviewCertification(@PathVariable Long id, @RequestBody Map<String, String> params) {
        VolunteerInfo v = volunteerInfoService.getById(id);
        if (v == null) return Result.error("志愿者不存在");

        String action = params.get("action");
        if ("approve".equals(action)) {
            v.setAuthStatus("APPROVED");
            volunteerInfoService.updateById(v);
            return Result.success("已审核通过");
        } else if ("reject".equals(action)) {
            v.setAuthStatus("REJECTED");
            v.setAuthComment(params.get("reason"));
            volunteerInfoService.updateById(v);
            return Result.success("已驳回");
        }
        return Result.error("操作无效");
    }

    /**
     * 拒绝志愿者
     */
    @PostMapping("/{id}/disable")
    public Result<Void> disableVolunteer(@PathVariable Long id) {
        VolunteerInfo volunteer = volunteerInfoService.getById(id);
        if (volunteer == null) {
            return Result.error("志愿者信息未找到");
        }
        volunteer.setUpdatedAt(LocalDateTime.now());
        volunteerInfoService.updateById(volunteer);
        return Result.success("志愿者已停用");
    }
}
