package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("service_evaluation")
public class ServiceEvaluation {

    @TableId
    private Long id;

    @TableField("task_id")
    private Long taskId;

    @TableField("assignment_id")
    private Long assignmentId;

    @TableField("elder_id")
    private Long elderId;

    @TableField("evaluator_id")
    private Long evaluatorId;

    @TableField("evaluator_type")
    private String evaluatorType;

    @TableField("rating")
    private Integer rating;

    @TableField("content")
    private String content;

    @TableField("images")
    private String images;

    @TableField("is_anonymous")
    private Integer isAnonymous;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
