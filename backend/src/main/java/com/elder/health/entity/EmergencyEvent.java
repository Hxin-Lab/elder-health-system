package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("emergency_event")
public class EmergencyEvent {

    @TableId
    private Long id;

    @TableField("event_type")
    private String eventType;

    @TableField("elder_id")
    private Long elderId;

    @TableField("trigger_id")
    private Long triggerId;

    @TableField("trigger_type")
    private String triggerType;

    @TableField("location")
    private String location;

    @TableField("latitude")
    private BigDecimal latitude;

    @TableField("longitude")
    private BigDecimal longitude;

    @TableField("description")
    private String description;

    @TableField("severity")
    private String severity;

    @TableField("status")
    private String status;

    @TableField("dispatcher_id")
    private Long dispatcherId;

    @TableField("assigned_volunteer_id")
    private Long assignedVolunteerId;

    @TableField("notified_family")
    private Integer notifiedFamily;

    @TableField("notified_community")
    private Integer notifiedCommunity;

    @TableField("resolved_at")
    private LocalDateTime resolvedAt;

    @TableField("result_desc")
    private String resultDesc;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
