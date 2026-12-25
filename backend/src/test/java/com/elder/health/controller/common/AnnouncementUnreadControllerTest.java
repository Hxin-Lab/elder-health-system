package com.elder.health.controller.common;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.elder.health.entity.Announcement;
import com.elder.health.entity.SysUser;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import static com.elder.health.support.QueryMocks.query;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnnouncementUnreadControllerTest {
    @Mock AnnouncementService announcements;
    @Mock AnnouncementReadRecordService reads;
    @Mock SysUserService users;
    @Mock CommunityAdminService admins;
    @InjectMocks AnnouncementUnreadController controller;

    @AfterEach void clearAuthentication() { SecurityContextHolder.clearContext(); }

    @Test void listAndUnreadCountUseTheSamePublishedCommunityAndAudienceFilters() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UserPrincipal(1L, "19900000001", "ELDER"), null));
        SysUser user = new SysUser(); user.setCommunityId(7L);
        when(users.getById(1L)).thenReturn(user);
        LambdaQueryChainWrapper<Announcement> query = query();
        when(announcements.lambdaQuery()).thenReturn(query);
        when(query.list()).thenReturn(List.of());
        assertTrue(controller.getList().getData().isEmpty());
        assertEquals(0L, controller.getUnreadCount().getData());
        verify(query, times(2)).eq(any(), eq("PUBLISHED"));
        verify(query, times(2)).eq(any(), eq(7L));
        verify(query, times(2)).in(any(), eq(List.of("ALL", "ELDER")));
        verifyNoInteractions(reads);
    }
}
