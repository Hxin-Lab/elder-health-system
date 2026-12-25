package com.elder.health.controller.common;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.elder.health.common.exception.BusinessException;
import com.elder.health.common.utils.JwtUtil;
import com.elder.health.dto.request.RegisterRequest;
import com.elder.health.entity.*;
import com.elder.health.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.elder.health.support.QueryMocks.query;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {
    @Mock SysUserService users;
    @Mock SysRoleService roles;
    @Mock SysUserRoleService userRoles;
    @Mock ElderInfoService elders;
    @Mock VolunteerInfoService volunteers;
    @Mock CommunityAdminService admins;
    @Mock SysCommunityService communities;
    @Mock JwtUtil jwt;
    @Spy com.elder.health.security.CompatiblePasswordEncoder passwordEncoder = new com.elder.health.security.CompatiblePasswordEncoder();
    @InjectMocks AuthController controller;

    RegisterRequest request(String role) {
        RegisterRequest request = new RegisterRequest();
        request.setPhone("19900000001"); request.setPassword("example123"); request.setRoleCode(role);
        return request;
    }
    @org.junit.jupiter.api.AfterEach void clearSecurityContext() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @ParameterizedTest @ValueSource(strings = {"", "123", "abcdefghijk", "12900000000"})
    void rejectsInvalidPhoneBeforeSaving(String phone) {
        assertEquals(500, controller.updatePhone(java.util.Map.of("newPhone", phone)).getCode());
        verifyNoInteractions(users);
    }

    SysUser phoneUser() {
        var principal = new com.elder.health.security.UserPrincipal(20L, "19900000001", "ELDER");
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(principal, null));
        SysUser user = new SysUser(); user.setId(20L); user.setPhone("19900000001");
        when(users.getById(20L)).thenReturn(user);
        return user;
    }

    @Test void rejectsOccupiedPhoneAndLeavesUserUnchanged() {
        SysUser user = phoneUser();
        when(users.findByPhone("19900000002")).thenReturn(new SysUser());
        assertEquals(500, controller.updatePhone(java.util.Map.of("newPhone", "19900000002")).getCode());
        verify(users, never()).updateById(any());
        assertNull(user.getNewPhone());
    }

    @Test void trimsPhoneAndSubmitsForAuditWithoutChangingLoginPhone() {
        SysUser user = phoneUser();
        assertEquals(200, controller.updatePhone(java.util.Map.of("newPhone", " 19900000002 ")).getCode());
        assertEquals("19900000002", user.getNewPhone());
        assertEquals("19900000001", user.getPhone());
        assertEquals(1, user.getPhoneAuditStatus());
        verify(users).updateById(user);
    }

    @Test @SuppressWarnings("unchecked")
    void successfulLegacyLoginUpgradesOnlyTheUnchangedPassword() {
        var login = new com.elder.health.dto.request.LoginRequest();
        login.setPhone("19900000001"); login.setPassword("example123");
        String oldHash = com.elder.health.common.utils.Md5Util.encrypt("example123");
        SysUser user = new SysUser(); user.setId(20L); user.setPhone(login.getPhone());
        user.setPassword(oldHash); user.setStatus(1);
        when(users.findByPhone(login.getPhone())).thenReturn(user);
        LambdaQueryChainWrapper<SysUserRole> roleQuery = query();
        when(userRoles.lambdaQuery()).thenReturn(roleQuery);
        var update = mock(com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper.class,
                call -> call.getMethod().getName().equals("update") ? true : call.getMock());
        when(users.lambdaUpdate()).thenReturn(update);
        assertEquals(200, controller.login(login).getCode());
        verify(update).eq(any(), eq(oldHash));
        ArgumentCaptor<Object> value = ArgumentCaptor.forClass(Object.class);
        verify(update).set(any(), value.capture());
        assertTrue(passwordEncoder.matches("example123", (String) value.getValue()));
        assertNotEquals(oldHash, value.getValue());
        verify(update).update();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"SUPER_ADMIN", "COMMUNITY_ADMIN", "UNKNOWN"})
    void rejectsPrivilegedAndUnknownRolesBeforeWriting(String role) {
        assertEquals(403, controller.register(request(role)).getCode());
        verifyNoInteractions(users, roles, userRoles, elders, volunteers);
    }

    @Test void rejectsMissingRoleConfigurationWithoutCreatingAnAccount() {
        LambdaQueryChainWrapper<SysRole> roleQuery = query();
        when(roles.lambdaQuery()).thenReturn(roleQuery);
        assertEquals(400, controller.register(request("FAMILY")).getCode());
        verifyNoInteractions(users, userRoles);
    }

    @Test void ordinaryFamilyRegistrationCreatesOnlyTheConfiguredRole() {
        LambdaQueryChainWrapper<SysRole> roleQuery = query();
        when(roles.lambdaQuery()).thenReturn(roleQuery);
        SysRole role = new SysRole(); role.setId(3L); role.setRoleCode("FAMILY");
        when(roleQuery.one()).thenReturn(role);
        when(users.save(any())).thenAnswer(call -> { ((SysUser) call.getArgument(0)).setId(20L); return true; });
        when(userRoles.save(any())).thenReturn(true);
        assertEquals(200, controller.register(request("FAMILY")).getCode());
        ArgumentCaptor<SysUserRole> saved = ArgumentCaptor.forClass(SysUserRole.class);
        verify(userRoles).save(saved.capture());
        assertEquals(20L, saved.getValue().getUserId()); assertEquals(3L, saved.getValue().getRoleId());
        verifyNoInteractions(elders, volunteers);
    }

    @Test void rolePersistenceFailureIsNotReportedAsSuccessfulRegistration() {
        LambdaQueryChainWrapper<SysRole> roleQuery = query();
        when(roles.lambdaQuery()).thenReturn(roleQuery);
        SysRole role = new SysRole(); role.setId(3L); when(roleQuery.one()).thenReturn(role);
        when(users.save(any())).thenReturn(true);
        assertThrows(BusinessException.class, () -> controller.register(request("FAMILY")));
        verifyNoInteractions(elders, volunteers);
    }

    @Test void loginRetainsTheTokenAndUserJsonContract() throws Exception {
        var login = new com.elder.health.dto.request.LoginRequest();
        login.setPhone("19900000001"); login.setPassword("example123");
        SysUser user = new SysUser(); user.setId(20L); user.setPhone(login.getPhone());
        user.setRealName("王阿姨"); user.setCommunityId(3L); user.setStatus(1);
        user.setPassword(passwordEncoder.encode(login.getPassword()));
        when(users.findByPhone(login.getPhone())).thenReturn(user);
        LambdaQueryChainWrapper<SysUserRole> roleQuery = query();
        when(userRoles.lambdaQuery()).thenReturn(roleQuery);
        SysUserRole assigned = new SysUserRole(); assigned.setRoleId(2L);
        when(roleQuery.one()).thenReturn(assigned);
        SysRole role = new SysRole(); role.setRoleCode("ELDER");
        when(roles.getById(2L)).thenReturn(role);
        when(jwt.generateToken(20L, login.getPhone(), "ELDER")).thenReturn("test-token");

        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        var json = mapper.readTree(mapper.writeValueAsString(controller.login(login)));
        assertEquals(200, json.get("code").asInt());
        var data = json.get("data");
        assertEquals("test-token", data.get("token").asText());
        assertEquals(mapper.readTree("""
                {"id":20,"phone":"19900000001","realName":"王阿姨","roles":["ELDER"],"communityId":3}
                """), data.get("user"));
    }

    @Test void userInfoResolvesTheCommunityName() {
        SysUser user = phoneUser(); user.setCommunityId(3L);
        var q = com.elder.health.support.QueryMocks.<SysUserRole>query();
        when(userRoles.lambdaQuery()).thenReturn(q);
        SysCommunity community = new SysCommunity(); community.setCommunityName("安康社区");
        when(communities.getById(3L)).thenReturn(community);
        assertEquals("安康社区", controller.userInfo().getData().getCommunityName());
    }
}
