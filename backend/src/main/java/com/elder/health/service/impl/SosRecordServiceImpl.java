package com.elder.health.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.SosRecord;
import com.elder.health.mapper.SosRecordMapper;
import com.elder.health.service.SosRecordService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class SosRecordServiceImpl extends ServiceImpl<SosRecordMapper, SosRecord> implements SosRecordService {

    @Override
    public SosRecord createSos(SosRecord sos) {
        sos.setStatus("PENDING");
        sos.setCreatedAt(LocalDateTime.now());
        baseMapper.insert(sos);
        return sos;
    }

    @Override
    public boolean handleSos(Long id, Long dispatcherId) {
        SosRecord record = new SosRecord();
        record.setId(id);
        record.setStatus("HANDLED");
        record.setDispatcherId(dispatcherId);
        return baseMapper.updateById(record) > 0;
    }
}
