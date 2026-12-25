package com.elder.health.controller.community;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.common.exception.BusinessException;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import com.elder.health.service.AnnouncementService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/community/announcements")
@RequiredArgsConstructor
public class CommunityAnnouncementController {

    private final AnnouncementService announcementService;
    private final AnnouncementReadRecordService announcementReadRecordService;
    private final CommunityAdminService communityAdminService;
    private final SysUserService sysUserService;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    private void requireReadAccess(Announcement announcement) {
        if (announcement == null) throw new BusinessException(404, "公告不存在");
        UserPrincipal user = getCurrentUser();
        if (user.isSuperAdmin()) return;
        CommunityAdmin admin = communityAdminService.lambdaQuery()
                .eq(CommunityAdmin::getUserId, user.getUserId()).one();
        if (admin == null || admin.getCommunityId() == null
                || !Objects.equals(admin.getCommunityId(), announcement.getCommunityId())) {
            throw new BusinessException(403, "无权查看其他社区的阅读记录");
        }
    }

    @GetMapping("/{id}/read-records")
    public Result<List<Map<String, Object>>> getReadRecords(@PathVariable Long id) {
        requireReadAccess(announcementService.getById(id));
        List<AnnouncementReadRecord> records = announcementReadRecordService.list(
                new LambdaQueryWrapper<AnnouncementReadRecord>()
                        .eq(AnnouncementReadRecord::getAnnouncementId, id)
                        .orderByDesc(AnnouncementReadRecord::getReadAt));
        List<Long> userIds = records.stream().map(AnnouncementReadRecord::getUserId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, SysUser> readers = userIds.isEmpty() ? Map.of() : sysUserService.listByIds(userIds)
                .stream().collect(Collectors.toMap(SysUser::getId, user -> user, (first, second) -> first));
        List<Map<String, Object>> result = new ArrayList<>();
        for (AnnouncementReadRecord record : records) {
            SysUser reader = readers.get(record.getUserId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("readerName", reader == null ? "已注销用户" : reader.getRealName());
            row.put("readerPhone", reader == null ? "" : reader.getPhone());
            row.put("readTime", record.getReadAt());
            result.add(row);
        }
        return Result.success(result);
    }

    /**
     * 分页获取公告信息
     */
    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> listAnnouncements(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long pageSize,
                                                       @RequestParam(required = false) String status,
                                                       @RequestParam(required = false) String startDate,
                                                       @RequestParam(required = false) String endDate) {
        UserPrincipal user = getCurrentUser();
        Long communityId = null;
        if (user.isSuperAdmin()) {
            // 超级管理员不限制社区
        } else {
            CommunityAdmin admin = communityAdminService.lambdaQuery()
                    .eq(CommunityAdmin::getUserId, user.getUserId()).one();
            if (admin != null) communityId = admin.getCommunityId();
        }

        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<Announcement>();
        if (communityId != null) {
            wrapper.eq(Announcement::getCommunityId, communityId);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(Announcement::getStatus, status);
        }
        if (startDate != null && !startDate.isBlank()) {
            wrapper.ge(Announcement::getPublishedAt, startDate + " 00:00:00");
        }
        if (endDate != null && !endDate.isBlank()) {
            wrapper.le(Announcement::getPublishedAt, endDate + " 23:59:59");
        }
        wrapper.orderByDesc(Announcement::getCreatedAt);

        Page<Announcement> announcementPage = announcementService.page(new Page<>(page, pageSize), wrapper);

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
            return map;
        }).collect(Collectors.toList());

        return PageResult.success(records, announcementPage.getTotal(), page, pageSize);
    }

    /**
     * 创建公告
     */
    @PostMapping
    public Result<Announcement> createAnnouncement(@RequestBody Announcement announcement) {
        UserPrincipal user = getCurrentUser();
        announcement.setPublisherId(user.getUserId());
        if (announcement.getCommunityId() == null) {
            // 从社区管理员信息获取 community_id
            CommunityAdmin admin = communityAdminService.getOne(
                    new LambdaQueryWrapper<CommunityAdmin>().eq(CommunityAdmin::getUserId, user.getUserId()));
            if (admin != null) announcement.setCommunityId(admin.getCommunityId());
        }
        if (announcement.getStatus() == null || announcement.getStatus().isBlank()) {
            announcement.setStatus("DRAFT");
        }
        if ("PUBLISHED".equals(announcement.getStatus())) {
            announcement.setPublishedAt(LocalDateTime.now());
        }
        announcement.setCreatedAt(LocalDateTime.now());
        announcementService.save(announcement);
        return Result.success("公告创建成功", announcement);
    }

    /**
     * 更新公告
     */
    @GetMapping("/{id}")
    public Result<Announcement> getAnnouncement(@PathVariable Long id) {
        Announcement announcement = announcementService.getById(id);
        if (announcement == null) return Result.error("公告不存在");
        return Result.success(announcement);
    }

    @PutMapping("/{id}")
    public Result<Announcement> updateAnnouncement(@PathVariable Long id,
                                                    @RequestBody Announcement announcement) {
        Announcement existing = announcementService.getById(id);
        if (existing == null) {
            return Result.error("Announcement not found");
        }
        announcement.setId(id);
        announcement.setUpdatedAt(LocalDateTime.now());
        // 发布时记录发布时间
        if ("PUBLISHED".equals(announcement.getStatus()) && !"PUBLISHED".equals(existing.getStatus())) {
            announcement.setPublishedAt(LocalDateTime.now());
        }
        // 下架时记录下线时间
        if ("OFFLINE".equals(announcement.getStatus()) && !"OFFLINE".equals(existing.getStatus())) {
            announcement.setOfflineAt(LocalDateTime.now());
        }
        announcementService.updateById(announcement);
        return Result.success("公告更新成功", announcementService.getById(id));
    }

    /**
     * 下线公告
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteAnnouncement(@PathVariable Long id) {
        Announcement existing = announcementService.getById(id);
        if (existing == null) {
            return Result.error("公告不存在");
        }
        existing.setStatus("OFFLINE");
        existing.setOfflineAt(LocalDateTime.now());
        announcementService.updateById(existing);
        return Result.success("公告已下线");
    }

    /**
     * 公告已读统计
     */
    @GetMapping("/{id}/read-stats")
    public Result<Map<String, Object>> getReadStats(@PathVariable Long id) {
        Announcement announcement = announcementService.getById(id);
        requireReadAccess(announcement);

        LambdaQueryWrapper<AnnouncementReadRecord> wrapper = new LambdaQueryWrapper<AnnouncementReadRecord>()
                .eq(AnnouncementReadRecord::getAnnouncementId, id);
        List<AnnouncementReadRecord> records = announcementReadRecordService.list(wrapper);

        return Result.success(Map.of(
                "announcementId", id,
                "title", announcement.getTitle(),
                "totalReads", records.size(),
                "readRecords", records
        ));
    }
}
