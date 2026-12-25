package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sos_record")
public class SosRecord {

    @TableId
    private Long id;

    @TableField("elder_id")
    private Long elderId;

    @TableField("user_id")
    private Long userId;

    @TableField("location")
    private String location;

    @TableField("latitude")
    private BigDecimal latitude;

    @TableField("longitude")
    private BigDecimal longitude;

    @TableField("description")
    private String description;

    @TableField("status")
    private String status;

    @TableField("dispatcher_id")
    private Long dispatcherId;

    @TableField("responded_at")
    private LocalDateTime respondedAt;

    @TableField("resolved_at")
    private LocalDateTime resolvedAt;

    @TableField("result_desc")
    private String resultDesc;

    @TableField("anomaly_flag")
    private Integer anomalyFlag;

    @TableField("anomaly_desc")
    private String anomalyDesc;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
