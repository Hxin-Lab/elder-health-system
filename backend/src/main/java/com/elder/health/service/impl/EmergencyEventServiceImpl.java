package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.EmergencyEvent;
import com.elder.health.mapper.EmergencyEventMapper;
import com.elder.health.service.EmergencyEventService;
import org.springframework.stereotype.Service;

@Service
public class EmergencyEventServiceImpl extends ServiceImpl<EmergencyEventMapper, EmergencyEvent> implements EmergencyEventService {
}
