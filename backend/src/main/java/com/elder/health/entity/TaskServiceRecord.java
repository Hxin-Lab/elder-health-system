package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("task_service_record")
public class TaskServiceRecord {

    @TableId
    private Long id;

    @TableField("assignment_id")
    private Long assignmentId;

    @TableField("task_id")
    private Long taskId;

    @TableField("volunteer_id")
    private Long volunteerId;

    @TableField("checkin_time")
    private LocalDateTime checkinTime;

    @TableField("checkin_photo")
    private String checkinPhoto;

    @TableField("checkout_time")
    private LocalDateTime checkoutTime;

    @TableField("checkout_photo")
    private String checkoutPhoto;

    @TableField("service_duration")
    private Integer serviceDuration;

    @TableField("anomaly_flag")
    private Integer anomalyFlag;

    @TableField("anomaly_desc")
    private String anomalyDesc;

    @TableField("created_at")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}
