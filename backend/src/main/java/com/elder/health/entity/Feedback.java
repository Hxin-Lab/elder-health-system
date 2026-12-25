package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("feedback")
public class Feedback {

    @TableId
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("user_type")
    private String userType;

    @TableField("feedback_type")
    private String feedbackType;

    @TableField("elder_id")
    private Long elderId;

    @TableField("task_id")
    private Long taskId;

    @TableField("title")
    private String title;

    @TableField("content")
    private String content;

    @TableField("images")
    private String images;

    @TableField("status")
    private String status;

    @TableField("handler_id")
    private Long handlerId;

    @TableField("handle_result")
    private String handleResult;

    @TableField("handled_at")
    private LocalDateTime handledAt;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
