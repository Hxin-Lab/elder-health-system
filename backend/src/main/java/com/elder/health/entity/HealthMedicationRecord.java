package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("health_medication_record")
public class HealthMedicationRecord {

    @TableId
    private Long id;

    @TableField("medication_id")
    private Long medicationId;

    @TableField("elder_id")
    private Long elderId;

    @TableField("scheduled_time")
    private LocalDateTime scheduledTime;

    @TableField("taken_time")
    private LocalDateTime takenTime;

    @TableField("status")
    private String status;

    @TableField("source")
    private String source;

    @TableField("operator_id")
    private Long operatorId;

    @TableField("remark")
    private String remark;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
