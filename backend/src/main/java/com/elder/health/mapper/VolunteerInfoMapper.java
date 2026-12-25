package com.elder.health.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.elder.health.dto.request.VolunteerParam;
import com.elder.health.dto.response.VolunteerResponse;
import com.elder.health.entity.VolunteerInfo;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface VolunteerInfoMapper extends BaseMapper<VolunteerInfo> {

    List<VolunteerResponse> findByCommunityIdAndStatusAndNameAndPhone(VolunteerParam volunteerParam);

    Long findCountByCommunityIdAndStatusAndNameAndPhone(VolunteerParam volunteerParam);
}
