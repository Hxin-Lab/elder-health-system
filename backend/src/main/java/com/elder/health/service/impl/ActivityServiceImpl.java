package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.Activity;
import com.elder.health.mapper.ActivityMapper;
import com.elder.health.service.ActivityService;
import org.springframework.stereotype.Service;

@Service
public class ActivityServiceImpl extends ServiceImpl<ActivityMapper, Activity> implements ActivityService {
}
