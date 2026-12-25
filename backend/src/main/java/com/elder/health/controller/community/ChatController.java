package com.elder.health.controller.community;

import com.elder.health.common.result.Result;
import com.elder.health.security.CurrentUser;
import com.elder.health.service.ChatConversationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;

/** 旧路由保留兼容，响应协议与公共聊天接口一致。 */
@RestController
@RequestMapping("/api/community/chat")
@RequiredArgsConstructor
public class ChatController {
    private final ChatConversationService chatConversationService;

    @GetMapping("/conversations")
    public Result<List<Map<String, Object>>> getConversations() {
        return Result.success(chatConversationService.listForUser(CurrentUser.require().getUserId()));
    }
}
