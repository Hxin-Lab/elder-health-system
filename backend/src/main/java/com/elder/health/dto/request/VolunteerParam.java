package com.elder.health.dto.request;

import lombok.Data;

@Data
public class VolunteerParam {
    private Integer page = 1;
    private Integer pageSize = 10;
    private Integer offset = (this.getPage() - 1) * this.getPageSize();
    private Long communityId;
    private String authStatus;
    private String name;
    private String phone;
}
