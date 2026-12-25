package com.elder.health.controller.elder;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/elder/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private final AnnouncementService announcementService;
    private final AnnouncementReadRecordService announcementReadRecordService;
    private final SysUserService sysUserService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
    }

    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize) {
        UserPrincipal principal = getCurrentUser();

        // 直接从 SysUser 获取社区ID（兼容长者/家属/志愿者）
        SysUser sysUser = sysUserService.getById(principal.getUserId());
        if (sysUser == null || sysUser.getCommunityId() == null) {
            return Result.error("未绑定社区");
        }

        // 根据角色确定可见的推送范围
        String role = principal.getRole();
        List<String> pushTypes = new ArrayList<>();
        pushTypes.add("ALL");
        if ("ELDER".equals(role)) {
            pushTypes.add("ELDER");
        } else if ("FAMILY".equals(role)) {
            pushTypes.add("FAMILY");
        } else if ("VOLUNTEER".equals(role)) {
            pushTypes.add("VOLUNTEER");
        }

        Page<Announcement> announcementPage = announcementService.lambdaQuery()
                .eq(Announcement::getCommunityId, sysUser.getCommunityId())
                .in(Announcement::getStatus, "PUBLISHED", "OFFLINE")
                .in(Announcement::getPushType, pushTypes)
                .orderByDesc(Announcement::getIsTop)
                .orderByDesc(Announcement::getPublishedAt)
                .page(new Page<>(page, pageSize));

        // 查询当前用户已读的公告ID
        final Set<Long> readIds;
        if (!announcementPage.getRecords().isEmpty()) {
            readIds = announcementReadRecordService.lambdaQuery()
                    .eq(AnnouncementReadRecord::getUserId, principal.getUserId())
                    .in(AnnouncementReadRecord::getAnnouncementId,
                            announcementPage.getRecords().stream().map(Announcement::getId).collect(Collectors.toList()))
                    .list()
                    .stream()
                    .map(AnnouncementReadRecord::getAnnouncementId)
                    .collect(Collectors.toSet());
        } else {
            readIds = Collections.emptySet();
        }

        List<Map<String, Object>> records = announcementPage.getRecords().stream().map(a -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", a.getId());
            map.put("communityId", a.getCommunityId());
            map.put("title", a.getTitle());
            map.put("content", a.getContent());
            map.put("coverImage", a.getCoverImage());
            map.put("pushType", a.getPushType());
            map.put("isTop", a.getIsTop());
            map.put("status", a.getStatus());
            map.put("publisherId", a.getPublisherId());
            map.put("publishedAt", a.getPublishedAt());
            map.put("offlineAt", a.getOfflineAt());
            map.put("createdAt", a.getCreatedAt());
            map.put("updatedAt", a.getUpdatedAt());
            map.put("read", readIds.contains(a.getId()));
            return map;
        }).collect(Collectors.toList());

        return PageResult.success(records, announcementPage.getTotal(), page, pageSize);
    }

    @GetMapping("/{id}")
    public Result<Announcement> detail(@PathVariable Long id) {
        UserPrincipal principal = (UserPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();

        Announcement announcement = announcementService.getById(id);
        if (announcement == null) {
            return Result.error("公告不存在");
        }

        AnnouncementReadRecord readRecord = announcementReadRecordService.lambdaQuery()
                .eq(AnnouncementReadRecord::getAnnouncementId, id)
                .eq(AnnouncementReadRecord::getUserId, principal.getUserId())
                .one();
        if (readRecord != null) {
            readRecord.setReadAt(LocalDateTime.now());
            announcementReadRecordService.updateById(readRecord);
        } else {
            readRecord = new AnnouncementReadRecord();
            readRecord.setAnnouncementId(id);
            readRecord.setUserId(principal.getUserId());
            readRecord.setReadAt(LocalDateTime.now());
            announcementReadRecordService.save(readRecord);
        }

        return Result.success(announcement);
    }
}
