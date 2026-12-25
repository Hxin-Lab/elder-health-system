package com.elder.health.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.SysUser;
import com.elder.health.mapper.SysUserMapper;
import com.elder.health.service.SysUserService;
import org.springframework.stereotype.Service;

@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    @Override
    public SysUser findByPhone(String phone) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getPhone, phone);
        return baseMapper.selectOne(wrapper);
    }

    @Override
    public boolean updatePhone(Long userId, String newPhone) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setPhone(newPhone);
        return baseMapper.updateById(user) > 0;
    }

    @Override
    public boolean auditPhoneChange(Long userId, int status) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setStatus(status);
        return baseMapper.updateById(user) > 0;
    }
}
