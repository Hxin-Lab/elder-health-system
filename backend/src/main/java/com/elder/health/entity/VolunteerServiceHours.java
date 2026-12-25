package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("volunteer_service_hours")
public class VolunteerServiceHours {

    @TableId
    private Long id;

    @TableField("volunteer_id")
    private Long volunteerId;

    @TableField("task_id")
    private Long taskId;

    @TableField("hours")
    private BigDecimal hours;

    @TableField("type")
    private String type;

    @TableField("description")
    private String description;

    @TableField("record_date")
    private LocalDate recordDate;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
