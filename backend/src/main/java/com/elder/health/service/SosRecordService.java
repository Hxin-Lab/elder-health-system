package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.entity.SosRecord;

public interface SosRecordService extends IService<SosRecord> {
    SosRecord createSos(SosRecord sos);
    boolean handleSos(Long id, Long dispatcherId);
}
