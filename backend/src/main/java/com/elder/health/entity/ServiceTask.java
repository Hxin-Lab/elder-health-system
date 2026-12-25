package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("service_task")
public class ServiceTask {

    @TableId
    private Long id;

    @TableField("community_id")
    private Long communityId;

    @TableField("task_type")
    private String taskType;

    @TableField("service_type")
    private String serviceType;

    @TableField("title")
    private String title;

    @TableField("description")
    private String description;

    @TableField("elder_id")
    private Long elderId;

    @TableField("requester_id")
    private Long requesterId;

    @TableField("requester_type")
    private String requesterType;

    @TableField("required_start")
    private LocalDateTime requiredStart;

    @TableField("required_end")
    private LocalDateTime requiredEnd;

    @TableField("estimated_hours")
    private BigDecimal estimatedHours;

    @TableField("actual_hours")
    private BigDecimal actualHours;

    @TableField("volunteer_num")
    private Integer volunteerNum;

    @TableField("location")
    private String location;

    @TableField("latitude")
    private BigDecimal latitude;

    @TableField("longitude")
    private BigDecimal longitude;

    @TableField("fee")
    private BigDecimal fee;

    @TableField("payment_method")
    private String paymentMethod;

    @TableField("status")
    private String status;

    @TableField("cancel_reason")
    private String cancelReason;

    @TableField("audit_status")
    private String auditStatus;

    @TableField("task_source")
    private String taskSource;

    @TableField("emergency_level")
    private String emergencyLevel;

    @TableField("publisher_id")
    private Long publisherId;

    @TableField("published_at")
    private LocalDateTime publishedAt;

    @TableField("completed_at")
    private LocalDateTime completedAt;

    @TableField("payer_id")
    private Long payerId;

    @TableField("paid_at")
    private LocalDateTime paidAt;

    @TableField("settled_at")
    private LocalDateTime settledAt;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
