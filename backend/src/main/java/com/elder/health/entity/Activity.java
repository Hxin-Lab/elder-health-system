package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("activity")
public class Activity {

    @TableId
    private Long id;

    @TableField("community_id")
    private Long communityId;

    @TableField("activity_type")
    private String activityType;

    @TableField("title")
    private String title;

    @TableField("description")
    private String description;

    @TableField("cover_image")
    private String coverImage;

    @TableField("location")
    private String location;

    @TableField("start_time")
    private LocalDateTime startTime;

    @TableField("end_time")
    private LocalDateTime endTime;

    @TableField("max_participants")
    private Integer maxParticipants;

    @TableField("current_count")
    private Integer currentCount;

    @TableField("registration_deadline")
    private LocalDateTime registrationDeadline;

    @TableField("status")
    private String status;

    @TableField("publisher_id")
    private Long publisherId;

    @TableField("latitude")
    private BigDecimal latitude;

    @TableField("longitude")
    private BigDecimal longitude;

    @TableField("checkin_code")
    private String checkinCode;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
