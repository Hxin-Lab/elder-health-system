package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.ActivityCheckin;
import com.elder.health.mapper.ActivityCheckinMapper;
import com.elder.health.service.ActivityCheckinService;
import org.springframework.stereotype.Service;

@Service
public class ActivityCheckinServiceImpl extends ServiceImpl<ActivityCheckinMapper, ActivityCheckin> implements ActivityCheckinService {
}
