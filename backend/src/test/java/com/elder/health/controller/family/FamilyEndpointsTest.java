package com.elder.health.controller.family;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.*;

import static com.elder.health.support.QueryMocks.query;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FamilyEndpointsTest {
    @BeforeAll static void initializeTableMetadata() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "test");
        TableInfoHelper.initTableInfo(assistant, FamilyBinding.class);
        TableInfoHelper.initTableInfo(assistant, AlertRecord.class);
    }
    @Mock FamilyBindingService bindings;
    @Mock ElderInfoService elders;
    @Mock SysUserService users;
    @Mock SysCommunityService communities;
    @Mock AlertRecordService alerts;
    @Mock ElderRiskLayerService risks;
    @InjectMocks FamilyBindingController bindingController;
    @InjectMocks FamilyAlertController alertController;

    @BeforeEach void login() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UserPrincipal(20L, "demo", "FAMILY"), null));
    }
    @AfterEach void logout() { SecurityContextHolder.clearContext(); }
    FamilyBinding binding(Long owner, String status) {
        FamilyBinding binding = new FamilyBinding(); binding.setId(1L); binding.setElderId(7L);
        binding.setFamilyUserId(owner); binding.setAuditStatus(status); return binding;
    }
    void approvedBindings(List<FamilyBinding> records) {
        LambdaQueryChainWrapper<FamilyBinding> query = query();
        when(bindings.lambdaQuery()).thenReturn(query); when(query.list()).thenReturn(records);
    }
    @Test void cannotCancelAnotherFamilysApplication() {
        when(bindings.getById(1L)).thenReturn(binding(99L, "PENDING"));
        assertEquals(403, bindingController.cancelApplication(1L).getCode());
        verify(bindings, never()).update(any(Wrapper.class));
    }
    @Test void reviewedApplicationCannotBeCancelled() {
        when(bindings.getById(1L)).thenReturn(binding(20L, "APPROVED"));
        assertEquals(409, bindingController.cancelApplication(1L).getCode());
        verify(bindings, never()).update(any(Wrapper.class));
    }
    @Test void ownPendingApplicationCanBeCancelled() {
        when(bindings.getById(1L)).thenReturn(binding(20L, "PENDING"));
        when(bindings.update(any(Wrapper.class))).thenReturn(true);
        assertEquals(200, bindingController.cancelApplication(1L).getCode());
    }
    @Test void cannotUnbindAnotherFamilysElder() {
        when(bindings.getById(1L)).thenReturn(binding(99L, "APPROVED"));
        assertEquals(403, bindingController.requestUnbind(1L, null).getCode());
        verify(bindings, never()).update(any(Wrapper.class));
    }
    @Test void familyWithoutBindingsCannotReadOrUpdateAllAlerts() {
        approvedBindings(List.of());
        assertEquals(0L, alertController.counts().getData().get("total"));
        assertEquals(200, alertController.markAllRead(null).getCode());
        verifyNoInteractions(alerts);
    }
    @Test void countsExposeTheFieldsUsedByTheFamilyPage() {
        approvedBindings(List.of(binding(20L, "APPROVED")));
        AlertRecord sos = new AlertRecord(); sos.setAlertType("SOS");
        when(alerts.list(any(Wrapper.class))).thenReturn(List.of(sos));
        Map<String, Long> counts = alertController.counts().getData();
        assertEquals(1L, counts.get("total")); assertEquals(1L, counts.get("SOS")); assertEquals(0L, counts.get("MEDICATION"));
    }
    @Test void cannotReadAnUnboundEldersAlert() {
        AlertRecord record = new AlertRecord(); record.setId(1L); record.setElderId(99L);
        when(alerts.getById(1L)).thenReturn(record); approvedBindings(List.of(binding(20L, "APPROVED")));
        assertEquals(403, alertController.markAsRead(1L).getCode());
        verify(alerts, never()).update(any(Wrapper.class));
    }

    @Test void markingAlertsReadKeepsEmergencyHandlingStateSeparate() {
        approvedBindings(List.of(binding(20L, "APPROVED")));
        assertEquals(200, alertController.markAllRead(Map.of("type", "SOS")).getCode());
        ArgumentCaptor<Wrapper> update = ArgumentCaptor.forClass(Wrapper.class);
        verify(alerts).update(update.capture());
        com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<?> wrapper =
                (com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<?>) update.getValue();
        String where = wrapper.getSqlSegment();
        assertTrue(where.contains("elder_id")); assertTrue(where.contains("status")); assertTrue(where.contains("alert_type"));
        assertTrue(wrapper.getSqlSet().contains("status"));
        Collection<Object> values = wrapper.getParamNameValuePairs().values();
        assertTrue(values.contains(7L)); assertTrue(values.contains("READ")); assertTrue(values.contains("UNREAD")); assertTrue(values.contains("SOS"));
        assertFalse(values.contains("RESOLVED"));
    }
}
