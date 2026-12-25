package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("elder_risk_layer")
public class ElderRiskLayer {

    @TableId
    private Long id;

    @TableField("elder_id")
    private Long elderId;

    @TableField("risk_level")
    private String riskLevel;

    @TableField("risk_score")
    private BigDecimal riskScore;

    @TableField("assessment_basis")
    private String assessmentBasis;

    @TableField("assessed_at")
    private LocalDateTime assessedAt;

    @TableField("next_follow_at")
    private LocalDateTime nextFollowAt;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
