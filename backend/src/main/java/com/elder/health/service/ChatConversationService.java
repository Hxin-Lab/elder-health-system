package com.elder.health.service;

import com.elder.health.entity.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatConversationService {
    private final ChatMessageService chatMessageService;
    private final SysUserService sysUserService;
    private final ElderInfoService elderInfoService;
    private final VolunteerInfoService volunteerInfoService;
    private final CommunityAdminService communityAdminService;
    private final FamilyBindingService familyBindingService;

    public List<Map<String, Object>> listForUser(Long myId) {
        List<ChatMessage> allMessages = chatMessageService.lambdaQuery()
                .and(w -> w.eq(ChatMessage::getSenderId, myId)
                        .or().eq(ChatMessage::getReceiverId, myId))
                .orderByDesc(ChatMessage::getCreatedAt)
                .list();
        Map<Long, ChatMessage> latestPerPeer = new HashMap<>();
        for (ChatMessage message : allMessages) {
            Long peerId = message.getSenderId().equals(myId)
                    ? message.getReceiverId() : message.getSenderId();
            ChatMessage previous = latestPerPeer.get(peerId);
            if (previous == null || (message.getCreatedAt() != null
                    && (previous.getCreatedAt() == null
                    || message.getCreatedAt().isAfter(previous.getCreatedAt())))) {
                latestPerPeer.put(peerId, message);
            }
        }

        List<Map<String, Object>> conversations = latestPerPeer.entrySet().stream()
                .sorted((a, b) -> {
                    ChatMessage ma = a.getValue();
                    ChatMessage mb = b.getValue();
                    boolean sa = "SOS".equals(ma.getMsgType());
                    boolean sb = "SOS".equals(mb.getMsgType());
                    if (sa != sb) return sa ? -1 : 1; // 紧急求助消息优先显示
                    LocalDateTime ta = ma.getCreatedAt();
                    LocalDateTime tb = mb.getCreatedAt();
                    if (ta == null) {
                        return tb == null ? 0 : 1;
                    }
                    if (tb == null) {
                        return -1;
                    }
                    return tb.compareTo(ta);
                })
                .map(e -> {
                    Long otherUserId = e.getKey();
                    ChatMessage msg = e.getValue();
                    SysUser otherUser = sysUserService.getById(otherUserId);
                    Map<String, Object> conv = new LinkedHashMap<>();
                    conv.put("otherUserId", otherUserId);
                    conv.put("contactName", otherUser != null ? otherUser.getRealName() : "未知用户");
                    conv.put("contactRole", roleName(otherUserId));
                    conv.put("lastMessage", msg.getContent());
                    conv.put("lastMessageType", msg.getMsgType());
                    conv.put("lastMessageTime", msg.getCreatedAt());
                    conv.put("unreadCount", countUnreadFrom(otherUserId, myId));
                    return conv;
                })
                .collect(Collectors.toList());

        return conversations;
    }

    public String roleName(Long userId) {
        ElderInfo elder = elderInfoService.findByUserId(userId);
        if (elder != null) {
            return "长者";
        }
        VolunteerInfo vi = volunteerInfoService.findByUserId(userId);
        if (vi != null) {
            return "志愿者";
        }
        CommunityAdmin ca = communityAdminService.lambdaQuery()
                .eq(CommunityAdmin::getUserId, userId).one();
        if (ca != null) {
            return "社区管理员";
        }
        long familyCount = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, userId)
                .eq(FamilyBinding::getAuditStatus, "APPROVED").count();
        if (familyCount > 0) {
            return "家属";
        }
        return "用户";
    }


    private long countUnreadFrom(Long fromUserId, Long toUserId) {
        return chatMessageService.lambdaQuery()
                .eq(ChatMessage::getSenderId, fromUserId)
                .eq(ChatMessage::getReceiverId, toUserId)
                .eq(ChatMessage::getIsRead, 0)
                .count();
    }
}
