package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.entity.ElderInfo;
import java.util.List;

public interface ElderInfoService extends IService<ElderInfo> {
    ElderInfo findByUserId(Long userId);
    List<ElderInfo> getElderByCommunityId(Long communityId);
}
