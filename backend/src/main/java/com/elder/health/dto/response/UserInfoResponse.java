package com.elder.health.dto.response;

import lombok.Data;
import java.util.List;

@Data
public class UserInfoResponse {
    private Long id;
    private String phone;
    private String realName;
    private String avatar;
    private Integer gender;
    private List<String> roles;
    private Long communityId;
    private String communityName;
    private Integer status;
}
