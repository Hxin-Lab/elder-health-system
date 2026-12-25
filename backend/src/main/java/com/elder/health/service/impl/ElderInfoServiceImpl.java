package com.elder.health.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.SysUser;
import com.elder.health.mapper.ElderInfoMapper;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ElderInfoServiceImpl extends ServiceImpl<ElderInfoMapper, ElderInfo> implements ElderInfoService {

    @Autowired
    private SysUserService sysUserService;

    @Override
    public ElderInfo findByUserId(Long userId) {
        LambdaQueryWrapper<ElderInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ElderInfo::getUserId, userId);
        return baseMapper.selectOne(wrapper);
    }

    @Override
    public List<ElderInfo> getElderByCommunityId(Long communityId) {
        // 根据社区id查找长者用户
        LambdaQueryWrapper<SysUser> userWrapper = new LambdaQueryWrapper<>();
        userWrapper.eq(SysUser::getCommunityId, communityId);
        List<SysUser> users = sysUserService.list(userWrapper);
        List<Long> userIds = users.stream().map(SysUser::getId).collect(Collectors.toList());
        if (userIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<ElderInfo> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(ElderInfo::getUserId, userIds);
        return baseMapper.selectList(wrapper);
    }
}
