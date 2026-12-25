package com.elder.health.controller.community;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.elder.health.common.exception.BusinessException;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import java.util.*;

import static com.elder.health.support.QueryMocks.query;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CommunityAnnouncementControllerTest {
    @Mock AnnouncementService announcements;
    @Mock AnnouncementReadRecordService records;
    @Mock CommunityAdminService admins;
    @Mock SysUserService users;
    @InjectMocks CommunityAnnouncementController controller;

    @BeforeEach void login() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new UserPrincipal(2L, "demo", "COMMUNITY_ADMIN"), null));
        Announcement announcement = new Announcement(); announcement.setId(1L); announcement.setCommunityId(10L);
        when(announcements.getById(1L)).thenReturn(announcement);
    }
    @AfterEach void logout() { SecurityContextHolder.clearContext(); }
    void community(Long id) {
        LambdaQueryChainWrapper<CommunityAdmin> q = query(); when(admins.lambdaQuery()).thenReturn(q);
        CommunityAdmin admin = new CommunityAdmin(); admin.setCommunityId(id); when(q.one()).thenReturn(admin);
    }
    @Test void anotherCommunityCannotSeeReaderDetails() {
        community(99L);
        assertEquals(403, assertThrows(BusinessException.class, () -> controller.getReadRecords(1L)).getCode());
        verifyNoInteractions(records, users);
    }
    @Test void readerDetailsMatchTheFrontendContract() {
        community(10L);
        AnnouncementReadRecord record = new AnnouncementReadRecord(); record.setUserId(7L); record.setReadAt(LocalDateTime.now());
        when(records.list(any(Wrapper.class))).thenReturn(List.of(record));
        SysUser user = new SysUser(); user.setId(7L); user.setRealName("测试读者"); user.setPhone("19900000001");
        when(users.listByIds(anyCollection())).thenReturn(List.of(user));
        Map<String, Object> row = controller.getReadRecords(1L).getData().get(0);
        assertEquals("测试读者", row.get("readerName")); assertEquals("19900000001", row.get("readerPhone")); assertEquals(record.getReadAt(), row.get("readTime"));
    }
}
