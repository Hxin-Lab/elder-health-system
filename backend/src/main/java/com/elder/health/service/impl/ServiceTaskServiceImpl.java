package com.elder.health.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.elder.health.entity.ServiceTask;
import com.elder.health.entity.TaskAssignment;
import com.elder.health.mapper.ServiceTaskMapper;
import com.elder.health.service.ServiceTaskService;
import com.elder.health.service.TaskAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ServiceTaskServiceImpl extends ServiceImpl<ServiceTaskMapper, ServiceTask> implements ServiceTaskService {

    private final TaskAssignmentService taskAssignmentService;

    @Override
    public List<ServiceTask> findPendingTasks(Long communityId) {
        LambdaQueryWrapper<ServiceTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ServiceTask::getCommunityId, communityId)
                .eq(ServiceTask::getStatus, "PENDING");
        return baseMapper.selectList(wrapper);
    }

    @Override
    public boolean assignTask(Long taskId, Long volunteerId, String assignType) {
        ServiceTask task = new ServiceTask();
        task.setId(taskId);
        task.setStatus("ASSIGNED");
        task.setUpdatedAt(LocalDateTime.now());
        return baseMapper.updateById(task) > 0;
    }

    @Override
    public boolean completeTask(Long taskId, Long serviceRecordId) {
        ServiceTask task = new ServiceTask();
        task.setId(taskId);
        task.setStatus("COMPLETED");
        task.setCompletedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        return baseMapper.updateById(task) > 0;
    }

    @Override
    public boolean confirmComplete(Long taskId) {
        ServiceTask task = new ServiceTask();
        task.setId(taskId);
        task.setStatus("WAIT_PAY");
        task.setUpdatedAt(LocalDateTime.now());
        boolean ok = baseMapper.updateById(task) > 0;
        syncAssignmentStatus(taskId, "WAIT_PAY");
        return ok;
    }

    @Override
    public boolean markPaid(Long taskId, Long payerId) {
        ServiceTask task = new ServiceTask();
        task.setId(taskId);
        task.setStatus("WAIT_SETTLE");
        task.setPayerId(payerId);
        task.setPaidAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        boolean ok = baseMapper.updateById(task) > 0;
        syncAssignmentStatus(taskId, "WAIT_SETTLE");
        return ok;
    }

    @Override
    public boolean confirmSettled(Long taskId) {
        ServiceTask task = new ServiceTask();
        task.setId(taskId);
        task.setStatus("COMPLETED");
        task.setSettledAt(LocalDateTime.now());
        task.setCompletedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        boolean ok = baseMapper.updateById(task) > 0;
        syncAssignmentStatus(taskId, "COMPLETED");
        return ok;
    }

    private void syncAssignmentStatus(Long taskId, String status) {
        TaskAssignment assignment = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getTaskId, taskId)
                .orderByDesc(TaskAssignment::getCreatedAt)
                .last("LIMIT 1")
                .one();
        if (assignment != null) {
            assignment.setStatus(status);
            assignment.setUpdatedAt(LocalDateTime.now());
            taskAssignmentService.updateById(assignment);
        }
    }
}
