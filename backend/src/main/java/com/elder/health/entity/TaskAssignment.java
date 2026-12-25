package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("task_assignment")
public class TaskAssignment {

    @TableId
    private Long id;

    @TableField("task_id")
    private Long taskId;

    @TableField("volunteer_id")
    private Long volunteerId;

    @TableField("assign_type")
    private String assignType;

    @TableField("status")
    private String status;

    @TableField("reject_reason")
    private String rejectReason;

    @TableField("accepted_at")
    private LocalDateTime acceptedAt;

    @TableField("rejected_at")
    private LocalDateTime rejectedAt;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
