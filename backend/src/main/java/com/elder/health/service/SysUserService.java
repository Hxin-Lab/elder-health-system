package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.entity.SysUser;

public interface SysUserService extends IService<SysUser> {
    SysUser findByPhone(String phone);
    boolean updatePhone(Long userId, String newPhone);
    boolean auditPhoneChange(Long userId, int status);
}
