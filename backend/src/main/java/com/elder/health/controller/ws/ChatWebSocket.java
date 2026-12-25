package com.elder.health.controller.ws;

import com.elder.health.common.utils.SpringContextHolder;
import com.elder.health.entity.ChatMessage;
import com.elder.health.service.ChatMessageService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@ServerEndpoint("/ws/chat/{userId}")
@Component
public class ChatWebSocket {

    // userId -> WebSocket Session
    private static final ConcurrentHashMap<Long, Session> SESSION_MAP = new ConcurrentHashMap<>();

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    private Long currentUserId;

    @OnOpen
    public void onOpen(Session session, @PathParam("userId") Long userId) {
        this.currentUserId = userId;

        // 同一用户替换相同存在的会话
        Session oldSession = SESSION_MAP.put(userId, session);
        if (oldSession != null && oldSession.isOpen()) {
            try {
                oldSession.close(new CloseReason(
                        CloseReason.CloseCodes.NORMAL_CLOSURE, "新会话已被打开"));
            } catch (IOException e) {
                log.warn("关闭会话失败，userId={}", userId, e);
            }
        }

        log.info("WebSocket连接：userId={}, sessionId={}", userId, session.getId());
        broadcastOnlineStatus(userId, true);
    }

    @OnMessage
    public void onMessage(String message, Session session) {
        if (currentUserId == null) {
            log.warn("连接完成前消息已被接收");
            return;
        }

        log.debug("接收消息，userId={}: {}", currentUserId, message);

        try {
            JsonNode root = OBJECT_MAPPER.readTree(message);

            long receiverId = root.get("receiverId").asLong();
            String content = root.get("content").asText();
            String msgType = root.has("msgType") ? root.get("msgType").asText() : "TEXT";
            String attachment = root.has("attachment") ? root.get("attachment").asText() : null;

            ChatMessage chatMsg = new ChatMessage();
            chatMsg.setSenderId(currentUserId);
            chatMsg.setReceiverId(receiverId);
            chatMsg.setContent(content);
            chatMsg.setMsgType(msgType);
            chatMsg.setFileUrl(attachment);
            chatMsg.setIsRead(0);
            chatMsg.setCreatedAt(LocalDateTime.now());

            ChatMessageService msgService = SpringContextHolder.getBean(ChatMessageService.class);
            msgService.save(chatMsg);

            // 在线接收消息
            Map<String, Object> dataMap = new HashMap<>();
            dataMap.put("id", chatMsg.getId());
            dataMap.put("fromUserId", currentUserId);
            dataMap.put("content", content);
            dataMap.put("msgType", msgType);
            dataMap.put("attachment", attachment != null ? attachment : "");
            dataMap.put("createTime", chatMsg.getCreatedAt().toString());

            Map<String, Object> outMsg = new HashMap<>();
            outMsg.put("type", "MESSAGE");
            outMsg.put("data", dataMap);
            String outJson = OBJECT_MAPPER.writeValueAsString(outMsg);

            Session receiverSession = SESSION_MAP.get(receiverId);
            if (receiverSession != null && receiverSession.isOpen()) {
                try {
                    receiverSession.getBasicRemote().sendText(outJson);
                } catch (IOException e) {
                    log.error("Failed to forward message to userId={}", receiverId, e);
                }
            }

            // 尝试发送
            Map<String, Object> ackData = new HashMap<>();
            ackData.put("id", chatMsg.getId());
            ackData.put("receiverId", receiverId);
            ackData.put("createTime", chatMsg.getCreatedAt().toString());
            ackData.put("status", receiverSession != null && receiverSession.isOpen() ? "DELIVERED" : "SENT");

            Map<String, Object> ack = new HashMap<>();
            ack.put("type", "ACK");
            ack.put("data", ackData);

            session.getBasicRemote().sendText(OBJECT_MAPPER.writeValueAsString(ack));

        } catch (Exception e) {
            log.error("错误处理消息，userId={}", currentUserId, e);
            sendError(session, "消息处理失败");
        }
    }

    @OnClose
    public void onClose(Session session) {
        if (currentUserId != null) {
            SESSION_MAP.remove(currentUserId);
            log.info("WebSocket连接失败: userId={}", currentUserId);
            broadcastOnlineStatus(currentUserId, false);
        }
    }

    @OnError
    public void onError(Session session, Throwable error) {
        log.error("WebSocket error for userId={}: {}", currentUserId, error.getMessage());
        // 会话关闭
        if (currentUserId != null) {
            SESSION_MAP.remove(currentUserId);
        }
    }

    // 通知所有连接到的在线用户
    private void broadcastOnlineStatus(Long userId, boolean online) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("userId", userId);
            data.put("online", online);

            Map<String, Object> statusMsg = new HashMap<>();
            statusMsg.put("type", "STATUS");
            statusMsg.put("data", data);
            String json = OBJECT_MAPPER.writeValueAsString(statusMsg);

            for (Map.Entry<Long, Session> entry : SESSION_MAP.entrySet()) {
                if (!entry.getKey().equals(userId) && entry.getValue().isOpen()) {
                    try {
                        entry.getValue().getBasicRemote().sendText(json);
                    } catch (IOException e) {
                        log.debug("通知失败， userId={}", entry.getKey(), e);
                    }
                }
            }
        } catch (Exception e) {
            log.error("广播在线连接失败", e);
        }
    }

    private void sendError(Session session, String message) {
        try {
            if (session.isOpen()) {
                Map<String, Object> data = new HashMap<>();
                data.put("message", message);

                Map<String, Object> errMsg = new HashMap<>();
                errMsg.put("type", "ERROR");
                errMsg.put("data", data);
                session.getBasicRemote().sendText(OBJECT_MAPPER.writeValueAsString(errMsg));
            }
        } catch (IOException e) {
            log.error("Failed to send error to session", e);
        }
    }

    public static boolean isOnline(Long userId) {
        Session session = SESSION_MAP.get(userId);
        return session != null && session.isOpen();
    }

    /**
     * 发送消息给用户
     * @return  发送结果
     */
    public static boolean sendToUser(Long userId, String jsonMessage) {
        Session session = SESSION_MAP.get(userId);
        if (session != null && session.isOpen()) {
            try {
                session.getBasicRemote().sendText(jsonMessage);
                return true;
            } catch (IOException e) {
                log.error("推送消息失败，userId={}", userId, e);
            }
        }
        return false;
    }
}
