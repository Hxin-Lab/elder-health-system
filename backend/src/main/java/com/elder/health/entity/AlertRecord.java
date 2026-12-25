package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("alert_record")
public class AlertRecord {

    @TableId
    private Long id;

    @TableField("elder_id")
    private Long elderId;

    @TableField("alert_type")
    private String alertType;

    @TableField("alert_level")
    private String alertLevel;

    @TableField("title")
    private String title;

    @TableField("content")
    private String content;

    @TableField("source")
    private String source;

    @TableField("related_id")
    private Long relatedId;

    @TableField("related_type")
    private String relatedType;

    @TableField("status")
    private String status;

    @TableField("handler_id")
    private Long handlerId;

    @TableField("handled_at")
    private LocalDateTime handledAt;

    @TableField("handle_result")
    private String handleResult;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
