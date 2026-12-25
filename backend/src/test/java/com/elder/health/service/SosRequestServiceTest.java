package com.elder.health.service;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.elder.health.common.exception.BusinessException;
import com.elder.health.controller.ws.ChatWebSocket;
import com.elder.health.entity.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.LocalDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.elder.health.support.QueryMocks.query;

@ExtendWith(MockitoExtension.class)
class SosRequestServiceTest {
    @Mock SosRecordService records;
    @Mock SysUserService users;
    @Mock FamilyBindingService bindings;
    @Mock CommunityAdminService admins;
    @Mock AlertRecordService alerts;
    @Mock ChatMessageService messages;
    LambdaQueryChainWrapper<FamilyBinding> bindingQuery = query();
    LambdaQueryChainWrapper<CommunityAdmin> adminQuery = query();
    SosRequestService service;
    ElderInfo elder;

    @BeforeEach void setup() {
        service = new SosRequestService(records, users, bindings, admins, alerts, messages, new ObjectMapper());
        elder = new ElderInfo(); elder.setId(7L); elder.setUserId(70L); elder.setAddress("演示社区");
        SysUser elderUser = new SysUser(); elderUser.setId(70L); elderUser.setCommunityId(1L); elderUser.setRealName("演示长者");
        when(users.getById(70L)).thenReturn(elderUser);
    }
    @AfterEach void clearSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) TransactionSynchronizationManager.clearSynchronization();
    }
    @Test void savesPendingRecordAndMessagesBeforeSendingAfterCommit() {
        when(records.createSos(any())).thenAnswer(invocation -> {
            SosRecord record = invocation.getArgument(0); record.setId(55L); record.setStatus("PENDING"); record.setCreatedAt(LocalDateTime.now()); return record;
        });
        when(alerts.save(any())).thenReturn(true);
        when(messages.save(any())).thenReturn(true);
        when(bindings.lambdaQuery()).thenReturn(bindingQuery);
        FamilyBinding self = new FamilyBinding(); self.setFamilyUserId(20L);
        FamilyBinding other = new FamilyBinding(); other.setFamilyUserId(21L);
        when(bindingQuery.list()).thenReturn(List.of(self, other, other));
        when(admins.lambdaQuery()).thenReturn(adminQuery);
        CommunityAdmin admin = new CommunityAdmin(); admin.setUserId(30L);
        when(adminQuery.list()).thenReturn(List.of(admin));
        SosRecord request = new SosRecord(); request.setId(999L); request.setStatus("RESOLVED"); request.setDispatcherId(999L);
        TransactionSynchronizationManager.initSynchronization();
        try (MockedStatic<ChatWebSocket> socket = mockStatic(ChatWebSocket.class)) {
            SosRecord saved = service.submit(request, elder, 20L, "FAMILY");
            assertEquals(55L, saved.getId()); assertEquals("PENDING", saved.getStatus());
            assertEquals(20L, saved.getUserId()); assertNull(saved.getDispatcherId());
            assertEquals("演示社区", saved.getLocation());
            socket.verifyNoInteractions();
            ArgumentCaptor<AlertRecord> alert = ArgumentCaptor.forClass(AlertRecord.class);
            verify(alerts).save(alert.capture()); assertEquals(55L, alert.getValue().getRelatedId());
            ArgumentCaptor<ChatMessage> chat = ArgumentCaptor.forClass(ChatMessage.class);
            verify(messages, times(2)).save(chat.capture());
            assertTrue(chat.getAllValues().stream().allMatch(message -> message.getSenderId().equals(20L)));
            TransactionSynchronizationManager.getSynchronizations().forEach(sync -> sync.afterCommit());
            socket.verify(() -> ChatWebSocket.sendToUser(eq(21L), contains("SOS")));
            socket.verify(() -> ChatWebSocket.sendToUser(eq(30L), contains("SOS")));
            socket.verifyNoMoreInteractions();
        }
    }
    @Test void doesNotSendWhenAlertPersistenceFails() {
        when(records.createSos(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(alerts.save(any())).thenReturn(false);
        try (MockedStatic<ChatWebSocket> socket = mockStatic(ChatWebSocket.class)) {
            assertThrows(BusinessException.class, () -> service.submit(new SosRecord(), elder, 20L, "FAMILY"));
            verifyNoInteractions(messages); socket.verifyNoInteractions();
        }
    }
}
