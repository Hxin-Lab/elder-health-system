package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.HealthSleep;
import com.elder.health.mapper.HealthSleepMapper;
import com.elder.health.service.HealthSleepService;
import org.springframework.stereotype.Service;

@Service
public class HealthSleepServiceImpl extends ServiceImpl<HealthSleepMapper, HealthSleep> implements HealthSleepService {
}
