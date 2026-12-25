package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.TaskServiceRecord;
import com.elder.health.mapper.TaskServiceRecordMapper;
import com.elder.health.service.TaskServiceRecordService;
import org.springframework.stereotype.Service;

@Service
public class TaskServiceRecordServiceImpl extends ServiceImpl<TaskServiceRecordMapper, TaskServiceRecord> implements TaskServiceRecordService {
}
