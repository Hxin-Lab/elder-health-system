package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("health_activity")
public class HealthActivity {

    @TableId
    private Long id;

    @TableField("elder_id")
    private Long elderId;

    @TableField("activity_date")
    private LocalDate activityDate;

    @TableField("activity_type")
    private String activityType;

    @TableField("duration_minutes")
    private Integer durationMinutes;

    @TableField("steps")
    private Integer steps;

    @TableField("calories")
    private BigDecimal calories;

    @TableField("target_met")
    private Integer targetMet;

    @TableField("source")
    private String source;

    @TableField("operator_id")
    private Long operatorId;

    @TableField("recorded_at")
    private LocalDateTime recordedAt;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField(exist = false)
    private Boolean isTodayUse = false;
}
