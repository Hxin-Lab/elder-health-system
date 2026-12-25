package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.HealthActivity;
import com.elder.health.mapper.HealthActivityMapper;
import com.elder.health.service.HealthActivityService;
import org.springframework.stereotype.Service;

@Service
public class HealthActivityServiceImpl extends ServiceImpl<HealthActivityMapper, HealthActivity> implements HealthActivityService {
}
