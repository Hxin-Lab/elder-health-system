package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("family_binding")
public class FamilyBinding {

    @TableId
    private Long id;

    @TableField("family_user_id")
    private Long familyUserId;

    @TableField("elder_id")
    private Long elderId;

    @TableField("relation")
    private String relation;

    @TableField("audit_status")
    private String auditStatus;

    @TableField("audit_comment")
    private String auditComment;

    @TableField("auditor_id")
    private Long auditorId;

    @TableField("audited_at")
    private LocalDateTime auditedAt;

    @TableField("unbound_reason")
    private String unboundReason;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
