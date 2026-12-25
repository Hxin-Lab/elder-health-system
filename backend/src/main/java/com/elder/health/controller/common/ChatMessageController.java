package com.elder.health.controller.common;

import com.elder.health.common.result.PageResult;
import com.elder.health.common.result.Result;
import com.elder.health.dto.response.ContactResponse;
import com.elder.health.entity.ChatMessage;
import com.elder.health.entity.CommunityAdmin;
import com.elder.health.entity.ElderInfo;
import com.elder.health.entity.FamilyBinding;
import com.elder.health.entity.ServiceTask;
import com.elder.health.entity.SysUser;
import com.elder.health.entity.TaskAssignment;
import com.elder.health.entity.VolunteerInfo;
import com.elder.health.security.CurrentUser;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.ChatMessageService;
import com.elder.health.service.ChatConversationService;
import com.elder.health.service.CommunityAdminService;
import com.elder.health.service.ElderInfoService;
import com.elder.health.service.FamilyBindingService;
import com.elder.health.service.ServiceTaskService;
import com.elder.health.service.SysUserService;
import com.elder.health.service.TaskAssignmentService;
import com.elder.health.service.VolunteerInfoService;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/common/chat")
@RequiredArgsConstructor
public class ChatMessageController {

    private final ChatConversationService chatConversationService;
    private final ChatMessageService chatMessageService;
    private final SysUserService sysUserService;
    private final ElderInfoService elderInfoService;
    private final FamilyBindingService familyBindingService;
    private final CommunityAdminService communityAdminService;
    private final VolunteerInfoService volunteerInfoService;
    private final ServiceTaskService serviceTaskService;
    private final TaskAssignmentService taskAssignmentService;

    @GetMapping("/contacts")
    public Result<List<ContactResponse>> getContacts() {
        UserPrincipal user = CurrentUser.require();
        Long myId = user.getUserId();
        String role = user.getRole();
        Map<Long, ContactResponse> contactMap = new LinkedHashMap<>();

        if ("COMMUNITY_ADMIN".equals(role)) {
            addCommunityContacts(contactMap, myId);
        } else if ("ELDER".equals(role)) {
            addFamilyContacts(contactMap, myId);
            addCommunityAdmin(contactMap, myId);
            addVolunteerContacts(contactMap, myId);
        } else if ("FAMILY".equals(role)) {
            addElderContactsForFamily(contactMap, myId);
            addCommunityAdmin(contactMap, myId);
        } else if ("VOLUNTEER".equals(role)) {
            addCommunityAdmin(contactMap, myId);
            addElderContactsForVolunteer(contactMap, myId);
        }

        return Result.success(new ArrayList<>(contactMap.values()));
    }

    private void addCommunityContacts(Map<Long, ContactResponse> map, Long adminUserId) {
        CommunityAdmin admin = communityAdminService.lambdaQuery()
                .eq(CommunityAdmin::getUserId, adminUserId).one();
        if (admin == null) return;
        Long communityId = admin.getCommunityId();
        List<SysUser> users = sysUserService.lambdaQuery()
                .eq(SysUser::getCommunityId, communityId)
                .list();
        for (SysUser u : users) {
            if (u.getId().equals(adminUserId)) continue; // 联系人列表排除本人
            addContact(map, u, chatConversationService.roleName(u.getId()));
        }
    }

    private void addFamilyContacts(Map<Long, ContactResponse> map, Long elderUserId) {
        ElderInfo elder = elderInfoService.findByUserId(elderUserId);
        if (elder == null) return;
        List<FamilyBinding> bindings = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getElderId, elder.getId())
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .list();
        for (FamilyBinding b : bindings) {
            SysUser u = sysUserService.getById(b.getFamilyUserId());
            if (u == null || u.getId().equals(elderUserId)) {
                continue;
            }
            addContact(map, u, "家属");
        }
    }

    private void addElderContactsForFamily(Map<Long, ContactResponse> map, Long familyUserId) {
        List<FamilyBinding> bindings = familyBindingService.lambdaQuery()
                .eq(FamilyBinding::getFamilyUserId, familyUserId)
                .eq(FamilyBinding::getAuditStatus, "APPROVED")
                .list();
        for (FamilyBinding b : bindings) {
            ElderInfo elder = elderInfoService.getById(b.getElderId());
            if (elder == null) {
                continue;
            }
            SysUser u = sysUserService.getById(elder.getUserId());
            if (u == null || u.getId().equals(familyUserId)) {
                continue;
            }
            addContact(map, u, "长者");
        }
    }

    private void addCommunityAdmin(Map<Long, ContactResponse> map, Long currentUserId) {
        SysUser me = sysUserService.getById(currentUserId);
        if (me == null || me.getCommunityId() == null) return;
        List<CommunityAdmin> admins = communityAdminService.lambdaQuery()
                .eq(CommunityAdmin::getCommunityId, me.getCommunityId())
                .list();
        for (CommunityAdmin ca : admins) {
            if (ca.getUserId().equals(currentUserId)) {
                continue;
            }
            SysUser u = sysUserService.getById(ca.getUserId());
            if (u == null) {
                continue;
            }
            addContact(map, u, "社区管理员");
        }
    }

    private void addVolunteerContacts(Map<Long, ContactResponse> map, Long elderUserId) {
        ElderInfo elder = elderInfoService.findByUserId(elderUserId);
        if (elder == null) return;
        List<ServiceTask> tasks = serviceTaskService.lambdaQuery()
                .eq(ServiceTask::getElderId, elder.getId())
                .list();
        for (ServiceTask task : tasks) {
            List<TaskAssignment> assignments = taskAssignmentService.lambdaQuery()
                    .eq(TaskAssignment::getTaskId, task.getId())
                    .list();
            for (TaskAssignment ta : assignments) {
                VolunteerInfo vi = volunteerInfoService.getById(ta.getVolunteerId());
                if (vi == null) {
                    continue;
                }
                SysUser u = sysUserService.getById(vi.getUserId());
                if (u == null || u.getId().equals(elderUserId)) {
                    continue;
                }
                addContact(map, u, "志愿者");
            }
        }
    }

    private void addElderContactsForVolunteer(Map<Long, ContactResponse> map, Long volunteerUserId) {
        VolunteerInfo vi = volunteerInfoService.findByUserId(volunteerUserId);
        if (vi == null) return;
        List<TaskAssignment> assignments = taskAssignmentService.lambdaQuery()
                .eq(TaskAssignment::getVolunteerId, vi.getId())
                .list();
        for (TaskAssignment ta : assignments) {
            ServiceTask task = serviceTaskService.getById(ta.getTaskId());
            if (task == null) {
                continue;
            }
            ElderInfo elder = elderInfoService.getById(task.getElderId());
            if (elder == null) {
                continue;
            }
            SysUser u = sysUserService.getById(elder.getUserId());
            if (u == null || u.getId().equals(volunteerUserId)) {
                continue;
            }
            addContact(map, u, "长者");
        }
    }

    private void addContact(Map<Long, ContactResponse> contacts, SysUser user, String role) {
        contacts.put(user.getId(), new ContactResponse(user.getId(), user.getRealName(), role));
    }

    @GetMapping("/conversations")
    public Result<List<Map<String, Object>>> getConversations() {
        return Result.success(chatConversationService.listForUser(CurrentUser.require().getUserId()));
    }

    @GetMapping("/history")
    public Result<PageResult<ChatMessage>> getHistory(
            @RequestParam Long userId,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize) {

        UserPrincipal currentUser = CurrentUser.require();
        Long myId = currentUser.getUserId();

        Page<ChatMessage> pageObj = new Page<>(page, pageSize);
        LambdaQueryWrapper<ChatMessage> wrapper = new LambdaQueryWrapper<ChatMessage>()
                .and(w -> w.and(q -> q.eq(ChatMessage::getSenderId, myId)
                                .eq(ChatMessage::getReceiverId, userId))
                        .or(q -> q.eq(ChatMessage::getSenderId, userId)
                                .eq(ChatMessage::getReceiverId, myId)))
                .orderByDesc(ChatMessage::getCreatedAt);

        chatMessageService.page(pageObj, wrapper);

        return PageResult.success(
                pageObj.getRecords(),
                pageObj.getTotal(),
                pageObj.getCurrent(),
                pageObj.getSize());
    }

    @GetMapping("/unread-count")
    public Result<Long> getUnreadCount() {
        UserPrincipal user = CurrentUser.require();
        long count = chatMessageService.lambdaQuery()
                .eq(ChatMessage::getReceiverId, user.getUserId())
                .eq(ChatMessage::getIsRead, 0)
                .count();
        return Result.success(count);
    }

    @PutMapping("/{id}/read")
    public Result<Void> markAsRead(@PathVariable Long id) {
        UserPrincipal user = CurrentUser.require();
        ChatMessage msg = chatMessageService.getById(id);
        if (msg == null) {
            return Result.error("消息不存在");
        }
        if (!msg.getReceiverId().equals(user.getUserId())) {
            return Result.error("无权操作该消息");
        }
        msg.setIsRead(1);
        chatMessageService.updateById(msg);
        return Result.success();
    }

    @PutMapping("/read-all/{fromUserId}")
    public Result<Void> markAllAsRead(@PathVariable Long fromUserId) {
        UserPrincipal user = CurrentUser.require();
        chatMessageService.lambdaUpdate()
                .eq(ChatMessage::getSenderId, fromUserId)
                .eq(ChatMessage::getReceiverId, user.getUserId())
                .eq(ChatMessage::getIsRead, 0)
                .set(ChatMessage::getIsRead, 1)
                .update();
        return Result.success();
    }

}
