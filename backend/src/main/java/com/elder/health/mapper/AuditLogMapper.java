package com.elder.health.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.elder.health.entity.AuditLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuditLogMapper extends BaseMapper<AuditLog> {
}
