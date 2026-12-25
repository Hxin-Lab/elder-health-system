package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("elder_info")
public class ElderInfo {

    @TableId
    private Long id;

    @TableField("user_id")
    private Long userId;

    @JsonIgnore
    @TableField("id_card")
    private String idCard;

    @TableField("emergency_contact")
    private String emergencyContact;

    @TableField("emergency_phone")
    private String emergencyPhone;

    @TableField("emergency_relation")
    private String emergencyRelation;

    @TableField("disease_tags")
    private String diseaseTags;

    @TableField("allergy_info")
    private String allergyInfo;

    @TableField("medication_tags")
    private String medicationTags;

    @TableField("blood_type")
    private String bloodType;

    @TableField("height")
    private BigDecimal height;

    @TableField("weight")
    private BigDecimal weight;

    @TableField("address")
    private String address;

    @TableField("living_status")
    private String livingStatus;

    @TableField("emergency_info")
    private String emergencyInfo;

    @TableField("created_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
