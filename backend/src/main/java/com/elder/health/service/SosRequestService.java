package com.elder.health.service;

import com.elder.health.common.exception.BusinessException;
import com.elder.health.controller.ws.ChatWebSocket;
import com.elder.health.entity.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class SosRequestService {
    private final SosRecordService sosRecordService;
    private final SysUserService sysUserService;
    private final FamilyBindingService familyBindingService;
    private final CommunityAdminService communityAdminService;
    private final AlertRecordService alertRecordService;
    private final ChatMessageService chatMessageService;
    private final ObjectMapper objectMapper;

    /** 保存求助及离线消息，事务提交后再推送在线通知。 */
    @Transactional
    public SosRecord submit(SosRecord request, ElderInfo elder, Long senderId, String source) {
        SysUser elderUser = sysUserService.getById(elder.getUserId());
        if (elderUser == null) throw new BusinessException(404, "长者账号不存在");
        String location = request.getLocation();
        if (location == null || location.isBlank()) location = elder.getAddress();
        String description = request.getDescription();
        if (description == null || description.isBlank()) {
            description = "FAMILY".equals(source) ? "家属为长者发起紧急求助" : "长者发起一键紧急求助";
        }
        if ((location != null && location.length() > 255) || description.length() > 2000) {
            throw new BusinessException(400, "求助位置或描述过长");
        }
        if ((request.getLatitude() != null && request.getLatitude().abs().compareTo(BigDecimal.valueOf(90)) > 0)
                || (request.getLongitude() != null && request.getLongitude().abs().compareTo(BigDecimal.valueOf(180)) > 0)) {
            throw new BusinessException(400, "求助坐标无效");
        }
        // 只接收允许填写的字段，身份、状态和处理结果始终由服务器生成。
        SosRecord record = new SosRecord();
        record.setElderId(elder.getId());
        record.setUserId(senderId);
        record.setLocation(location);
        record.setDescription(description.trim());
        record.setLatitude(request.getLatitude());
        record.setLongitude(request.getLongitude());
        sosRecordService.createSos(record);

        AlertRecord alert = new AlertRecord();
        alert.setElderId(elder.getId());
        alert.setAlertType("SOS");
        alert.setAlertLevel("CRITICAL");
        alert.setTitle("FAMILY".equals(source) ? "家属紧急求助" : "长者紧急求助");
        alert.setContent(record.getDescription());
        alert.setSource(source);
        alert.setRelatedId(record.getId());
        alert.setRelatedType("SOS_RECORD");
        alert.setStatus("UNREAD");
        alert.setCreatedAt(LocalDateTime.now());
        if (!alertRecordService.save(alert)) throw new BusinessException("保存求助告警失败");

        Set<Long> recipients = new LinkedHashSet<>();
        familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getElderId, elder.getId())
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .list().forEach(binding -> recipients.add(binding.getFamilyUserId()));
        if (elderUser.getCommunityId() != null) {
            communityAdminService.lambdaQuery().eq(CommunityAdmin::getCommunityId, elderUser.getCommunityId())
                    .list().forEach(admin -> recipients.add(admin.getUserId()));
        }
        recipients.remove(null);
        recipients.remove(senderId);
        for (Long receiverId : recipients) {
            ChatMessage message = new ChatMessage();
            message.setSenderId(senderId);
            message.setReceiverId(receiverId);
            message.setContent("【紧急求助】" + record.getDescription());
            message.setMsgType("SOS");
            message.setIsRead(0);
            message.setCreatedAt(LocalDateTime.now());
            if (!chatMessageService.save(message)) throw new BusinessException("保存求助通知失败");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", record.getId());
        data.put("elderId", elder.getId());
        data.put("elderName", elderUser.getRealName());
        data.put("elderPhone", elderUser.getPhone());
        data.put("description", record.getDescription());
        data.put("latitude", record.getLatitude());
        data.put("longitude", record.getLongitude());
        data.put("status", record.getStatus());
        data.put("createdAt", record.getCreatedAt() != null ? record.getCreatedAt().toString() : null);
        try {
            String json = objectMapper.writeValueAsString(Map.of("type", "SOS", "data", data));
            Runnable push = () -> recipients.forEach(receiverId -> {
                try { ChatWebSocket.sendToUser(receiverId, json); }
                catch (Exception ex) { log.warn("推送SOS通知失败，receiverId={}", receiverId, ex); }
            });
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCommit() { push.run(); }
                });
            } else {
                push.run();
            }
        } catch (JsonProcessingException ex) {
            // 在线推送失败时，社区求助列表和离线消息仍可查询已提交的记录。
            log.warn("SOS通知序列化失败，sosId={}", record.getId(), ex);
        }
        return record;
    }
}
