package com.elder.health.controller.common;

import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.dto.request.PageParam;
import com.elder.health.entity.Notification;
import com.elder.health.security.CurrentUser;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.NotificationService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/common/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public Result<PageResult<Notification>> listNotifications(PageParam pageParam) {
        UserPrincipal principal = CurrentUser.require();

        Page<Notification> page = new Page<>(pageParam.getPage(), pageParam.getPageSize());
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, principal.getUserId())
                .orderByDesc(Notification::getCreatedAt);

        notificationService.page(page, wrapper);

        return PageResult.success(
                page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }

    @GetMapping("/unread-count")
    public Result<Long> unreadCount() {
        UserPrincipal principal = CurrentUser.require();

        long count = notificationService.lambdaQuery()
                .eq(Notification::getUserId, principal.getUserId())
                .eq(Notification::getIsRead, 0)
                .count();

        return Result.success(count);
    }

    @PutMapping("/{id}/read")
    public Result<Void> markAsRead(@PathVariable Long id) {
        UserPrincipal principal = CurrentUser.require();

        Notification notification = notificationService.getById(id);
        if (notification == null) {
            return Result.error("通知不存在");
        }
        if (!notification.getUserId().equals(principal.getUserId())) {
            return Result.error("无权操作该通知");
        }

        notification.setIsRead(1);
        notificationService.updateById(notification);

        return Result.success();
    }

    @PutMapping("/read-all")
    public Result<Void> markAllAsRead() {
        UserPrincipal principal = CurrentUser.require();

        List<Notification> unreadList = notificationService.lambdaQuery()
                .eq(Notification::getUserId, principal.getUserId())
                .eq(Notification::getIsRead, 0)
                .list();

        for (Notification notification : unreadList) {
            notification.setIsRead(1);
        }
        notificationService.updateBatchById(unreadList);

        return Result.success();
    }
}
