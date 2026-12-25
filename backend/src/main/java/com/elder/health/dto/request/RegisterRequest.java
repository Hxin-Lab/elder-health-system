package com.elder.health.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

@Data
public class RegisterRequest {
    private String phone;
    private String password;
    private String realName;
    private Long communityId;
    @JsonAlias("role")
    private String roleCode;
}
