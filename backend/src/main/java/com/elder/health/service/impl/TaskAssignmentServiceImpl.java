package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.TaskAssignment;
import com.elder.health.mapper.TaskAssignmentMapper;
import com.elder.health.service.TaskAssignmentService;
import org.springframework.stereotype.Service;

@Service
public class TaskAssignmentServiceImpl extends ServiceImpl<TaskAssignmentMapper, TaskAssignment> implements TaskAssignmentService {
}
