package com.elder.health.controller.family;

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
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.elder.health.support.QueryMocks.query;

@ExtendWith(MockitoExtension.class)
class FamilyDashboardControllerTest {
    @Mock FamilyBindingService familyBindingService;
    @Mock ElderInfoService elderInfoService;
    @Mock SosRequestService sosRequestService;
    @InjectMocks FamilyDashboardController controller;
    LambdaQueryChainWrapper<FamilyBinding> bindings = query();

    @BeforeEach void login() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new UserPrincipal(20L, "demo", "FAMILY"), null));
    }
    @AfterEach void clearLogin() { SecurityContextHolder.clearContext(); }
    @Test void rejectsSosForUnboundElder() {
        when(familyBindingService.lambdaQuery()).thenReturn(bindings);
        when(bindings.count()).thenReturn(0L);
        SosRecord request = new SosRecord(); request.setElderId(7L);
        assertEquals(403, controller.triggerSos(request).getCode());
        verifyNoInteractions(sosRequestService);
    }
    @Test void createsCommunitySosForApprovedBinding() {
        when(familyBindingService.lambdaQuery()).thenReturn(bindings);
        when(bindings.count()).thenReturn(1L);
        ElderInfo elder = new ElderInfo(); elder.setId(7L); elder.setUserId(70L);
        when(elderInfoService.getById(7L)).thenReturn(elder);
        SosRecord request = new SosRecord(); request.setElderId(7L);
        assertEquals(200, controller.triggerSos(request).getCode());
        verify(sosRequestService).submit(request, elder, 20L, "FAMILY");
    }
    @Test void rejectsMissingElderWithoutSavingAnything() {
        assertNotEquals(200, controller.triggerSos(new SosRecord()).getCode());
        verifyNoInteractions(sosRequestService, familyBindingService);
    }
}
