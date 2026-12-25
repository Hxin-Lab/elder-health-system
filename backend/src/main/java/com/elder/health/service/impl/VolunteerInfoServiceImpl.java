package com.elder.health.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.common.exception.BusinessException;
import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.dto.request.VolunteerParam;
import com.elder.health.dto.response.VolunteerResponse;
import com.elder.health.entity.CommunityAdmin;
import com.elder.health.entity.SysUser;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.CommunityAdminService;
import com.elder.health.service.VolunteerInfoService;
import com.elder.health.entity.VolunteerInfo;
import com.elder.health.mapper.VolunteerInfoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class VolunteerInfoServiceImpl extends ServiceImpl<VolunteerInfoMapper, VolunteerInfo> implements VolunteerInfoService {

    private final CommunityAdminService communityAdminService;
    private final VolunteerInfoMapper volunteerInfoMapper;

    private UserPrincipal getCurrentUser() {
        return (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    private Long getCurrentCommunityId() {
        UserPrincipal user = getCurrentUser();
        LambdaQueryWrapper<CommunityAdmin> wrapper = new LambdaQueryWrapper<CommunityAdmin>()
                .eq(CommunityAdmin::getUserId, user.getUserId());
        CommunityAdmin admin = communityAdminService.getOne(wrapper);
        return admin != null ? admin.getCommunityId() : null;
    }

    @Override
    public Result<PageResult<VolunteerResponse>> listVolunteers(int page, int pageSize, String authStatus, String name, String phone) {
        UserPrincipal currentUser = getCurrentUser();
        List<VolunteerInfo> volunteers;
        if (currentUser.isSuperAdmin()) {
            volunteers = this.list();
        }
            Long communityId = getCurrentCommunityId();
            if (communityId == null) {
                new BusinessException("未找到所属社区");
            }
            VolunteerParam volunteerParam = new VolunteerParam();
            volunteerParam.setCommunityId(communityId);
            volunteerParam.setPage(page);
            volunteerParam.setPageSize(pageSize);
            volunteerParam.setAuthStatus(authStatus);
            volunteerParam.setName(name);
            volunteerParam.setPhone(phone);

            List<VolunteerResponse> volunteerResponseList = volunteerInfoMapper.findByCommunityIdAndStatusAndNameAndPhone(volunteerParam);
            Long total = volunteerInfoMapper.findCountByCommunityIdAndStatusAndNameAndPhone(volunteerParam);
        return PageResult.success(volunteerResponseList, total, page, pageSize);
    }

    @Override
    public VolunteerInfo findByUserId(Long userId) {
        LambdaQueryWrapper<VolunteerInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VolunteerInfo::getUserId, userId);
        return baseMapper.selectOne(wrapper);
    }

    @Override
    public List<VolunteerInfo> findByCommunityId(Long communityId) {
        LambdaQueryWrapper<VolunteerInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(VolunteerInfo::getCommunityId, communityId);
        return baseMapper.selectList(wrapper);
    }

    @Override
    public boolean approveAuth(Long id, Long auditorId) {
        VolunteerInfo volunteer = new VolunteerInfo();
        volunteer.setId(id);
        volunteer.setAuthStatus("APPROVED");
        volunteer.setUpdatedAt(LocalDateTime.now());
        return baseMapper.updateById(volunteer) > 0;
    }
}
