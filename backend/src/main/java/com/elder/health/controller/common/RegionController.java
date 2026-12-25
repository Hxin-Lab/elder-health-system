package com.elder.health.controller.common;

import com.elder.health.common.result.Result;
import com.elder.health.entity.SysCommunity;
import com.elder.health.entity.SysRegion;
import com.elder.health.entity.SysUser;
import com.elder.health.service.SysCommunityService;
import com.elder.health.service.SysRegionService;
import com.elder.health.service.SysUserService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/common/region")
@RequiredArgsConstructor
public class RegionController {

    private final SysRegionService sysRegionService;
    private final SysCommunityService sysCommunityService;
    private final SysUserService sysUserService;

    @GetMapping("/list")
    public Result<List<SysRegion>> listRegions(@RequestParam String level,
                                                @RequestParam(required = false) Long parentId) {
        LambdaQueryWrapper<SysRegion> wrapper = new LambdaQueryWrapper<>();
        switch (level) {
            case "province" -> {
                wrapper.eq(SysRegion::getLevel, 1)
                       .orderByAsc(SysRegion::getSortOrder);
            }
            case "city" -> {
                if (parentId == null) {
                    return Result.error("城市需要父id");
                }
                wrapper.eq(SysRegion::getParentId, parentId)
                       .eq(SysRegion::getLevel, 2)
                       .orderByAsc(SysRegion::getSortOrder);
            }
            case "district" -> {
                if (parentId == null) {
                    return Result.error("区的级别是有父id");
                }
                wrapper.eq(SysRegion::getParentId, parentId)
                       .eq(SysRegion::getLevel, 3)
                       .orderByAsc(SysRegion::getSortOrder);
            }
            default -> {
                return Result.error("无效的值,必须是省/市/区");
            }
        }
        return Result.success(sysRegionService.list(wrapper));
    }

    @GetMapping("/provinces")
    public Result<List<SysRegion>> listProvinces() {
        List<SysRegion> provinces = sysRegionService.lambdaQuery()
                .eq(SysRegion::getLevel, 1)
                .orderByAsc(SysRegion::getSortOrder)
                .list();
        return Result.success(provinces);
    }

    @GetMapping("/children/{parentId}")
    public Result<List<SysRegion>> listChildren(@PathVariable Long parentId) {
        List<SysRegion> children = sysRegionService.lambdaQuery()
                .eq(SysRegion::getParentId, parentId)
                .orderByAsc(SysRegion::getSortOrder)
                .list();
        return Result.success(children);
    }

    @GetMapping("/all")
    public Result<List<SysRegion>> getAllRegions() {
        return Result.success(sysRegionService.list());
    }

    @GetMapping("/community/all")
    public Result<List<SysCommunity>> getAllCommunities() {
        return Result.success(sysCommunityService.list());
    }

    @GetMapping("/community/list")
    public Result<List<SysCommunity>> listCommunities(@RequestParam Long regionId) {
        List<SysCommunity> communities = sysCommunityService.lambdaQuery()
                .eq(SysCommunity::getRegionId, regionId)
                .eq(SysCommunity::getStatus, 1)
                .list();
        return Result.success(communities);
    }

    @PostMapping("/community")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<SysCommunity> createCommunity(@RequestBody SysCommunity community) {
        community.setCreatedAt(LocalDateTime.now());
        community.setUpdatedAt(LocalDateTime.now());
        if (community.getStatus() == null) {
            community.setStatus(1);
        }
        sysCommunityService.save(community);
        return Result.success("创建成功", community);
    }

    @PutMapping("/community/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<SysCommunity> updateCommunity(@PathVariable Long id,
                                                 @RequestBody SysCommunity community) {
        SysCommunity existing = sysCommunityService.getById(id);
        if (existing == null) {
            return Result.error("社区不存在");
        }
        community.setId(id);
        community.setCreatedAt(existing.getCreatedAt());
        community.setUpdatedAt(LocalDateTime.now());
        sysCommunityService.updateById(community);
        return Result.success("更新成功", community);
    }

    @DeleteMapping("/community/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<Void> deleteCommunity(@PathVariable Long id) {
        SysCommunity community = sysCommunityService.getById(id);
        if (community == null) {
            return Result.error("社区不存在");
        }

        long activeUserCount = sysUserService.lambdaQuery()
                .eq(SysUser::getCommunityId, id)
                .eq(SysUser::getStatus, 1)
                .count();
        if (activeUserCount > 0) {
            return Result.error("该社区下存在活跃用户，无法删除");
        }

        sysCommunityService.removeById(id);
        return Result.success("删除成功");
    }
}
