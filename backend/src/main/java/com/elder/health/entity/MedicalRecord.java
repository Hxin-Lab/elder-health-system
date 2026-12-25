package com.elder.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("medical_record")
public class MedicalRecord {

    @TableId
    private Long id;

    @TableField("elder_id")
    private Long elderId;

    @TableField("user_id")
    private Long userId;

    @TableField("record_type")
    private String recordType;

    @TableField("title")
    private String title;

    @TableField("file_url")
    private String fileUrl;

    @TableField("original_name")
    private String originalName;

    @TableField("file_size")
    private Long fileSize;

    @TableField("ocr_status")
    private String ocrStatus;

    @TableField("ocr_text")
    private String ocrText;

    @TableField("abnormal_items")
    private String abnormalItems;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
