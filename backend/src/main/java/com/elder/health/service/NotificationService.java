package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.entity.Notification;
import java.util.List;

public interface NotificationService extends IService<Notification> {
    Notification sendNotification(Notification notification);
    List<Notification> findUnreadNotifications(Long userId);
}
