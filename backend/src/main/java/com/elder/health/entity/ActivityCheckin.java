package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("activity_checkin")
public class ActivityCheckin {

    @TableId
    private Long id;

    @TableField("registration_id")
    private Long registrationId;

    @TableField("activity_id")
    private Long activityId;

    @TableField("elder_id")
    private Long elderId;

    @TableField("checkin_method")
    private String checkinMethod;

    @TableField("latitude")
    private BigDecimal latitude;

    @TableField("longitude")
    private BigDecimal longitude;

    @TableField("checkin_at")
    private LocalDateTime checkinAt;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
