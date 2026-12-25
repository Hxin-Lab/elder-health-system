package com.elder.health.controller.common;

import com.elder.health.common.result.Result;
import com.elder.health.entity.Announcement;
import com.elder.health.entity.AnnouncementReadRecord;
import com.elder.health.entity.CommunityAdmin;
import com.elder.health.entity.SysUser;
import com.elder.health.security.CurrentUser;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.AnnouncementReadRecordService;
import com.elder.health.service.AnnouncementService;
import com.elder.health.service.CommunityAdminService;
import com.elder.health.service.SysUserService;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/common/announcements")
@RequiredArgsConstructor
public class AnnouncementUnreadController {

    private final AnnouncementService announcementService;
    private final AnnouncementReadRecordService announcementReadRecordService;
    private final SysUserService sysUserService;
    private final CommunityAdminService communityAdminService;

    private List<String> getPushTypesForRole(String role) {
        if (role == null) {
            return List.of("ALL");
        }
        return switch (role) {
            case "COMMUNITY_ADMIN" -> List.of("ALL", "ELDER", "FAMILY", "VOLUNTEER");
            case "ELDER", "FAMILY", "VOLUNTEER" -> List.of("ALL", role);
            default -> List.of("ALL");
        };
    }

    @GetMapping("/list")
    public Result<List<Announcement>> getList() {
        UserPrincipal user = CurrentUser.require();
        Long communityId = getUserCommunityId(user);
        if (communityId == null) {
            return Result.success(List.of());
        }

        return Result.success(findAnnouncements(communityId, user.getRole()));
    }

    @GetMapping("/unread-count")
    public Result<Long> getUnreadCount() {
        UserPrincipal user = CurrentUser.require();
        Long communityId = getUserCommunityId(user);
        if (communityId == null) {
            return Result.success(0L);
        }

        List<Announcement> announcements = findAnnouncements(communityId, user.getRole());

        if (announcements.isEmpty()) {
            return Result.success(0L);
        }

        Set<Long> readIds = announcementReadRecordService.lambdaQuery()
                .eq(AnnouncementReadRecord::getUserId, user.getUserId())
                .in(AnnouncementReadRecord::getAnnouncementId,
                        announcements.stream().map(Announcement::getId).toList())
                .list()
                .stream()
                .map(AnnouncementReadRecord::getAnnouncementId)
                .collect(Collectors.toSet());

        long unreadCount = announcements.stream()
                .filter(a -> !readIds.contains(a.getId()))
                .count();

        return Result.success(unreadCount);
    }

    private List<Announcement> findAnnouncements(Long communityId, String role) {
        return announcementService.lambdaQuery()
                .eq(Announcement::getCommunityId, communityId)
                .eq(Announcement::getStatus, "PUBLISHED")
                .in(Announcement::getPushType, getPushTypesForRole(role))
                .orderByDesc(Announcement::getPublishedAt)
                .list();
    }

    private Long getUserCommunityId(UserPrincipal user) {
        String role = user.getRole();
        if ("COMMUNITY_ADMIN".equals(role)) {
            CommunityAdmin admin = communityAdminService.lambdaQuery()
                    .eq(CommunityAdmin::getUserId, user.getUserId()).one();
            return admin != null ? admin.getCommunityId() : null;
        }
        SysUser sysUser = sysUserService.getById(user.getUserId());
        return sysUser != null ? sysUser.getCommunityId() : null;
    }
}
