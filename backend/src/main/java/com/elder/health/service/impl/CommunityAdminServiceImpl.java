package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.CommunityAdmin;
import com.elder.health.mapper.CommunityAdminMapper;
import com.elder.health.service.CommunityAdminService;
import org.springframework.stereotype.Service;

@Service
public class CommunityAdminServiceImpl extends ServiceImpl<CommunityAdminMapper, CommunityAdmin> implements CommunityAdminService {
}
