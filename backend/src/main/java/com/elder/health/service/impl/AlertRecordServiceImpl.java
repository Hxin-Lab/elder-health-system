package com.elder.health.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.AlertRecord;
import com.elder.health.mapper.AlertRecordMapper;
import com.elder.health.service.AlertRecordService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AlertRecordServiceImpl extends ServiceImpl<AlertRecordMapper, AlertRecord> implements AlertRecordService {

    @Override
    public AlertRecord createAlert(AlertRecord alert) {
        alert.setStatus("UNCONFIRMED");
        alert.setCreatedAt(LocalDateTime.now());
        baseMapper.insert(alert);
        return alert;
    }

    @Override
    public List<AlertRecord> findUnreadAlerts(Long elderId) {
        LambdaQueryWrapper<AlertRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlertRecord::getElderId, elderId)
                .eq(AlertRecord::getStatus, "UNCONFIRMED");
        return baseMapper.selectList(wrapper);
    }
}
