package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("health_sleep")
public class HealthSleep {

    @TableId
    private Long id;

    @TableField("elder_id")
    private Long elderId;

    @TableField("sleep_date")
    private LocalDate sleepDate;

    @TableField("total_minutes")
    private Integer totalMinutes;

    @TableField("deep_minutes")
    private Integer deepMinutes;

    @TableField("light_minutes")
    private Integer lightMinutes;

    @TableField("quality")
    private String quality;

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
