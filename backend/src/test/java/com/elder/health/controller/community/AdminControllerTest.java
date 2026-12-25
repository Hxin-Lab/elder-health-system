package com.elder.health.controller.community;

import com.elder.health.common.exception.BusinessException;
import com.elder.health.entity.*;
import com.elder.health.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.SimpleTransactionStatus;
import java.util.Map;
import static com.elder.health.support.QueryMocks.query;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {
    @Mock SysUserService users;
    @Mock SysRoleService roles;
    @Mock SysUserRoleService userRoles;
    @Mock CommunityAdminService admins;
    @Mock SysCommunityService communities;
    @Mock PasswordEncoder passwords;
    @InjectMocks AdminController controller;
    final Map<String,Object> input = Map.of("phone", "19900000001", "communityId", 3L, "realName", "管理员");

    void configureRole() {
        SysCommunity community = new SysCommunity(); community.setId(3L); community.setStatus(1);
        when(communities.getById(3L)).thenReturn(community);
        var q = com.elder.health.support.QueryMocks.<SysRole>query(); when(roles.lambdaQuery()).thenReturn(q);
        SysRole role = new SysRole(); role.setId(2L); when(q.one()).thenReturn(role);
        when(passwords.encode(anyString())).thenReturn("encoded");
        when(users.save(any())).thenAnswer(call -> { ((SysUser)call.getArgument(0)).setId(8L); return true; });
    }

    @Test void invalidCommunityDoesNotWriteAnAccount() {
        assertEquals(400, controller.createAdmin(input).getCode());
        verify(users, never()).save(any()); verifyNoInteractions(userRoles, admins);
    }

    @Test void missingRoleConfigurationDoesNotWriteAnAccount() {
        SysCommunity community = new SysCommunity(); community.setStatus(1);
        when(communities.getById(3L)).thenReturn(community);
        when(roles.lambdaQuery()).thenReturn(query());
        assertEquals(400, controller.createAdmin(input).getCode());
        verify(users, never()).save(any()); verifyNoInteractions(userRoles, admins);
    }

    @Test void communityIsStoredWithTheFirstAccountInsert() {
        configureRole(); when(userRoles.save(any())).thenReturn(true); when(admins.save(any())).thenReturn(true);
        assertEquals(200, controller.createAdmin(input).getCode());
        var saved = ArgumentCaptor.forClass(SysUser.class); verify(users).save(saved.capture());
        assertEquals(3L, saved.getValue().getCommunityId()); verify(users, never()).updateById(any());
    }

    @Test void failedCommunityRelationshipRollsBackTheWholeTransaction() {
        configureRole(); when(userRoles.save(any())).thenReturn(true);
        PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
        var status = new SimpleTransactionStatus(); when(transactions.getTransaction(any())).thenReturn(status);
        ProxyFactory factory = new ProxyFactory(controller); factory.setProxyTargetClass(true);
        factory.addAdvice(new TransactionInterceptor(transactions, new AnnotationTransactionAttributeSource()));
        AdminController proxy = (AdminController) factory.getProxy();
        assertThrows(BusinessException.class, () -> proxy.createAdmin(input));
        verify(transactions).rollback(status); verify(transactions, never()).commit(any());
    }
}
