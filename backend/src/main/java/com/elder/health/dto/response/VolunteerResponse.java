package com.elder.health.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class VolunteerResponse {
    private Long id;
    private  String realName;
    private String phone;
    private String idCard;
    private Integer gender;
    private LocalDate birthday;
    private String emergencyContact;
    private String emergencyPhone;
    private Long userId;
    private String authStatus;
    private BigDecimal totalHours;
    private Integer totalTasks;
    private BigDecimal rating;
    private String skillTags;
    private LocalDateTime createdAt;
}
