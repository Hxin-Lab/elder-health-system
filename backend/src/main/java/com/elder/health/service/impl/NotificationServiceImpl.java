package com.elder.health.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.Notification;
import com.elder.health.mapper.NotificationMapper;
import com.elder.health.service.NotificationService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification> implements NotificationService {

    @Override
    public Notification sendNotification(Notification notification) {
        notification.setIsRead(0);
        notification.setCreatedAt(LocalDateTime.now());
        baseMapper.insert(notification);
        return notification;
    }

    @Override
    public List<Notification> findUnreadNotifications(Long userId) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, 0);
        return baseMapper.selectList(wrapper);
    }
}
