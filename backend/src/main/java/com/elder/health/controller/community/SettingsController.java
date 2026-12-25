package com.elder.health.controller.community;

import com.elder.health.common.result.Result;
import com.elder.health.entity.CommunityAdmin;
import com.elder.health.entity.SysCommunity;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.CommunityAdminService;
import com.elder.health.service.SysCommunityService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/community/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final SysCommunityService sysCommunityService;
    private final CommunityAdminService communityAdminService;

    private UserPrincipal getCurrentUser() {
        Object p = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (p instanceof UserPrincipal) return (UserPrincipal) p;
        throw new RuntimeException("未登录");
    }

    private Long getCurrentCommunityId() {
        UserPrincipal user = getCurrentUser();
        CommunityAdmin admin = communityAdminService.lambdaQuery()
                .eq(CommunityAdmin::getUserId, user.getUserId()).one();
        return admin != null ? admin.getCommunityId() : null;
    }

    @GetMapping
    public Result<Map<String, Object>> getSettings() {
        Long communityId = getCurrentCommunityId();
        if (communityId == null) return Result.error("未找到所属社区");

        SysCommunity c = sysCommunityService.getById(communityId);
        if (c == null) return Result.error("社区不存在");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", c.getId());
        data.put("name", c.getCommunityName());
        data.put("address", c.getAddress());
        data.put("phone", c.getContactPhone());
        data.put("regionId", c.getRegionId());
        return Result.success(data);
    }

    @PutMapping
    public Result<Void> updateSettings(@RequestBody Map<String, Object> params) {
        Long communityId = getCurrentCommunityId();
        if (communityId == null) return Result.error("未找到所属社区");

        SysCommunity c = sysCommunityService.getById(communityId);
        if (c == null) return Result.error("社区不存在");

        if (params.containsKey("name")) c.setCommunityName((String) params.get("name"));
        if (params.containsKey("address")) c.setAddress((String) params.get("address"));
        if (params.containsKey("phone")) c.setContactPhone((String) params.get("phone"));
        c.setUpdatedAt(LocalDateTime.now());
        sysCommunityService.updateById(c);
        return Result.success("保存成功");
    }
}
