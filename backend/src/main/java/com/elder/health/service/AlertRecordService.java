package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.entity.AlertRecord;
import java.util.List;

public interface AlertRecordService extends IService<AlertRecord> {
    AlertRecord createAlert(AlertRecord alert);
    List<AlertRecord> findUnreadAlerts(Long elderId);
}
