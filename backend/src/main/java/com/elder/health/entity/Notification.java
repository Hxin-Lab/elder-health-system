package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("notification")
public class Notification {

    @TableId
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("title")
    private String title;

    @TableField("content")
    private String content;

    @TableField("notify_type")
    private String notifyType;

    @TableField("related_id")
    private Long relatedId;

    @TableField("related_type")
    private String relatedType;

    @TableField("priority")
    private String priority;

    @TableField("is_read")
    private Integer isRead;

    @TableField("read_at")
    private LocalDateTime readAt;

    @TableField("sender_id")
    private Long senderId;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
