package com.elder.health.controller.common;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.elder.health.entity.ChatMessage;
import com.elder.health.entity.ElderInfo;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatMessageControllerTest {
    @Mock ChatMessageService messages;
    @Mock SysUserService users;
    @Mock ElderInfoService elders;
    @Mock FamilyBindingService bindings;
    @Mock CommunityAdminService admins;
    @Mock VolunteerInfoService volunteers;
    @Mock ServiceTaskService tasks;
    @Mock TaskAssignmentService assignments;
    @InjectMocks ChatConversationService controller;

    @AfterEach void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    ChatMessage message(long sender, long receiver, String content, String type, LocalDateTime time) {
        ChatMessage message = new ChatMessage();
        message.setSenderId(sender);
        message.setReceiverId(receiver);
        message.setContent(content);
        message.setMsgType(type);
        message.setCreatedAt(time);
        return message;
    }

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> conversations(List<ChatMessage> input) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UserPrincipal(1L, "19900000001", "ELDER"), null));
        Set<String> chain = Set.of("and", "eq", "orderByDesc");
        LambdaQueryChainWrapper<ChatMessage> query = mock(LambdaQueryChainWrapper.class, call ->
                chain.contains(call.getMethod().getName()) ? call.getMock()
                        : Answers.RETURNS_DEFAULTS.answer(call));
        when(messages.lambdaQuery()).thenReturn(query);
        when(query.list()).thenReturn(input);
        when(elders.findByUserId(anyLong())).thenReturn(new ElderInfo());
        return controller.listForUser(1L);
    }

    @Test void keepsLatestMessageAcrossBothDirectionsAndPrioritizesEmergency() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 30, 10, 0);
        List<Map<String, Object>> result = conversations(List.of(
                message(1, 2, "较早消息", "TEXT", now.minusHours(1)),
                message(2, 1, "最新消息", "TEXT", now),
                message(3, 1, "紧急求助", "SOS", now.minusDays(1)),
                message(1, 2, "缺少时间", "TEXT", null)));
        assertEquals(2, result.size());
        assertEquals(3L, result.get(0).get("otherUserId"));
        assertEquals("最新消息", result.get(1).get("lastMessage"));
    }

    @Test void handlesMissingTimesAndKeepsFirstMessageWhenTimesMatch() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 30, 10, 0);
        List<Map<String, Object>> result = conversations(List.of(
                message(2, 1, "无时间甲", "TEXT", null),
                message(3, 1, "无时间乙", "TEXT", null),
                message(4, 1, "时间相同的第一条", "TEXT", now),
                message(1, 4, "时间相同的第二条", "TEXT", now)));
        assertEquals(3, result.size());
        assertEquals(4L, result.get(0).get("otherUserId"));
        assertEquals("时间相同的第一条", result.get(0).get("lastMessage"));
        assertNull(result.get(1).get("lastMessageTime"));
        assertNull(result.get(2).get("lastMessageTime"));
    }
}
