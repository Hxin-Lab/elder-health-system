package com.elder.health.controller.common;

import com.elder.health.dto.request.RegisterRequest;
import com.elder.health.common.result.PageResult;
import com.elder.health.entity.SysCommunity;
import com.elder.health.entity.SysUser;
import com.elder.health.security.CurrentUser;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import com.elder.health.controller.community.ChatController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ContractReviewTest {
    @Test void registrationAcceptsCanonicalAndLegacyFields() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        for (String field : List.of("roleCode", "role")) {
            assertEquals("VOLUNTEER", mapper.readValue("{\"" + field + "\":\"VOLUNTEER\"}", RegisterRequest.class).getRoleCode());
        }
        RegisterRequest request = new RegisterRequest(); request.setRoleCode("ELDER");
        assertTrue(mapper.valueToTree(request).has("roleCode"));
    }

    @Test void databaseAndMemoryPagesBothUseRecords() {
        var json = new ObjectMapper().valueToTree(PageResult.success(List.of("item"), 1, 1, 10).getData());
        assertTrue(json.has("records")); assertFalse(json.has("list"));
        assertEquals("item", json.get("records").get(0).asText());
    }

    @Test void bothConversationRoutesReturnTheSameRealUnreadCount() {
        ChatConversationService service = mock(ChatConversationService.class);
        var rows = List.<Map<String, Object>>of(Map.of("otherUserId", 2L, "unreadCount", 3L));
        when(service.listForUser(1L)).thenReturn(rows);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UserPrincipal(1L, "19900000001", "COMMUNITY_ADMIN"), null));
        try {
            var common = new ChatMessageController(service, null, null, null, null, null, null, null, null);
            assertSame(rows, common.getConversations().getData());
            assertSame(rows, new ChatController(service).getConversations().getData());
        } finally { SecurityContextHolder.clearContext(); }
    }
}
