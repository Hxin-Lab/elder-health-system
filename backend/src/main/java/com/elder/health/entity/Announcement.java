package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("announcement")
public class Announcement {

    @TableId
    private Long id;

    @TableField("community_id")
    private Long communityId;

    @TableField("title")
    private String title;

    @TableField("content")
    private String content;

    @TableField("cover_image")
    private String coverImage;

    @TableField("push_type")
    private String pushType;

    @TableField("is_top")
    private Integer isTop;

    @TableField("status")
    private String status;

    @TableField("publisher_id")
    private Long publisherId;

    @TableField("published_at")
    private LocalDateTime publishedAt;

    @TableField("offline_at")
    private LocalDateTime offlineAt;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
