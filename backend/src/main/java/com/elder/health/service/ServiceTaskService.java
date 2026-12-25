package com.elder.health.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.elder.health.entity.ServiceTask;
import java.util.List;

public interface ServiceTaskService extends IService<ServiceTask> {
    List<ServiceTask> findPendingTasks(Long communityId);
    boolean assignTask(Long taskId, Long volunteerId, String assignType);
    boolean completeTask(Long taskId, Long serviceRecordId);

    /** 家属/社区/长者确认任务完成：WAIT_CONFIRM -> WAIT_PAY */
    boolean confirmComplete(Long taskId);
    /** 付款方点击「我已付款」：WAIT_PAY -> WAIT_SETTLE */
    boolean markPaid(Long taskId, Long payerId);
    /** 志愿者确认到账：WAIT_SETTLE -> COMPLETED */
    boolean confirmSettled(Long taskId);
}
