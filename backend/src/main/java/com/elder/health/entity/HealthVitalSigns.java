package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("health_vital_signs")
public class HealthVitalSigns {

    @TableId
    private Long id;

    @TableField("elder_id")
    private Long elderId;

    @TableField("type")
    private String type;

    @TableField("value")
    private String value;

    @TableField("unit")
    private String unit;

    @TableField("systolic")
    private Integer systolic;

    @TableField("diastolic")
    private Integer diastolic;

    @TableField("blood_sugar")
    private BigDecimal bloodSugar;

    @TableField("heart_rate")
    private Integer heartRate;

    @TableField("evaluation")
    private String evaluation;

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
