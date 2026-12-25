package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("activity_registration")
public class ActivityRegistration {

    @TableId
    private Long id;

    @TableField("activity_id")
    private Long activityId;

    @TableField("elder_id")
    private Long elderId;

    @TableField("registrant_id")
    private Long registrantId;

    @TableField("status")
    private String status;

    @TableField("cancelled_at")
    private LocalDateTime cancelledAt;

    @TableField("cancel_reason")
    private String cancelReason;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
