package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.AuditLog;
import com.elder.health.mapper.AuditLogMapper;
import com.elder.health.service.AuditLogService;
import org.springframework.stereotype.Service;

@Service
public class AuditLogServiceImpl extends ServiceImpl<AuditLogMapper, AuditLog> implements AuditLogService {
}
