package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.dto.response.VolunteerResponse;
import com.elder.health.entity.VolunteerInfo;
import java.util.List;
import java.util.Map;

public interface VolunteerInfoService extends IService<VolunteerInfo> {
    VolunteerInfo findByUserId(Long userId);
    List<VolunteerInfo> findByCommunityId(Long communityId);
    boolean approveAuth(Long id, Long auditorId);

    Result<PageResult<VolunteerResponse>> listVolunteers(int page, int pageSize, String authStatus, String name, String phone);
}
