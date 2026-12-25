package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("volunteer_info")
public class VolunteerInfo {

    @TableId
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("community_id")
    private Long communityId;

    @TableField("real_name")
    private String realName;

    @TableField("id_card")
    private String idCard;

    @TableField("emergency_contact")
    private String emergencyContact;

    @TableField("emergency_phone")
    private String emergencyPhone;

    @TableField("skill_tags")
    private String skillTags;

    @TableField("payment_qrcode")
    private String paymentQrcode;

    @TableField("payment_qrcode_type")
    private String paymentQrcodeType;

    @TableField("auth_status")
    private String authStatus;

    @TableField("auth_comment")
    private String authComment;

    @TableField("total_hours")
    private BigDecimal totalHours;

    @TableField("total_tasks")
    private Integer totalTasks;

    @TableField("rating")
    private BigDecimal rating;

    @TableField("level")
    private Integer level;

    @TableField("auditor_id")
    private Long auditorId;

    @TableField("audited_at")
    private LocalDateTime auditedAt;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
