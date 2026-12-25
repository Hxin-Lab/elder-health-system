package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("announcement_read_record")
public class AnnouncementReadRecord {

    @TableId
    private Long id;

    @TableField("announcement_id")
    private Long announcementId;

    @TableField("user_id")
    private Long userId;

    @TableField("read_at")
    private LocalDateTime readAt;
}
