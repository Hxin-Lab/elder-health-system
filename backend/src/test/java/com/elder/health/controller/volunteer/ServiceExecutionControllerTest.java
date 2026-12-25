package com.elder.health.controller.volunteer;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.elder.health.common.exception.BusinessException;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import com.elder.health.service.impl.HealthMonitorService;
import static com.elder.health.support.QueryMocks.query;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServiceExecutionControllerTest {
    @Mock TaskAssignmentService assignments;
    @Mock TaskServiceRecordService records;
    @Mock ServiceTaskService tasks;
    @Mock HealthVitalSignsService vitals;
    @Mock HealthMedicationRecordService medicationRecords;
    @Mock HealthMedicationService medications;
    @Mock VolunteerInfoService volunteers;
    @Mock VolunteerServiceHoursService hours;
    @Mock NotificationService notifications;
    @Mock FamilyBindingService bindings;
    @Mock HealthMonitorService monitor;
    LambdaQueryChainWrapper<TaskAssignment> assignmentQuery = query();
    LambdaQueryChainWrapper<TaskServiceRecord> recordQuery = query();
    @InjectMocks ServiceExecutionController controller;
    TaskAssignment assignment;
    VolunteerInfo volunteer;
    ServiceTask task;
    @BeforeEach void setup() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new UserPrincipal(10L, "demo", "VOLUNTEER"), null));
        volunteer = new VolunteerInfo(); volunteer.setId(9L);
        when(volunteers.findByUserId(10L)).thenReturn(volunteer);
        when(assignments.lambdaQuery()).thenReturn(assignmentQuery);
        assignment = new TaskAssignment(); assignment.setId(2L); assignment.setVolunteerId(9L); assignment.setTaskId(3L); assignment.setStatus("IN_PROGRESS");
        when(assignmentQuery.one()).thenReturn(assignment);
        task = new ServiceTask(); task.setId(3L); task.setStatus("IN_PROGRESS"); task.setTaskType("PAID");
    }
    @AfterEach void clearLogin() { SecurityContextHolder.clearContext(); }
    void serviceRecord(TaskServiceRecord record) {
        when(tasks.getById(3L)).thenReturn(task);
        when(records.lambdaQuery()).thenReturn(recordQuery);
        when(recordQuery.one()).thenReturn(record);
    }
    @Test void refusesAnotherVolunteersTask() {
        assignment.setVolunteerId(99L);
        BusinessException error = assertThrows(BusinessException.class, () -> controller.checkin(2L, null));
        assertEquals(403, error.getCode()); verifyNoInteractions(records);
    }
    @Test void refusesCheckoutBeforeCheckin() {
        serviceRecord(null);
        assertThrows(BusinessException.class, () -> controller.checkout(2L, null));
        verify(records, never()).saveOrUpdate(any()); verifyNoInteractions(hours);
    }
    @Test void repeatedCheckinDoesNotResetStartTime() {
        TaskServiceRecord record = new TaskServiceRecord(); LocalDateTime started = LocalDateTime.now().minusHours(1); record.setCheckinTime(started);
        serviceRecord(record);
        assertThrows(BusinessException.class, () -> controller.checkin(2L, null));
        assertEquals(started, record.getCheckinTime()); verify(records, never()).saveOrUpdate(any());
    }
    @Test void paidCheckoutRequiresConfirmationAndCountsTimeOnlyOnce() {
        task.setElderId(7L);
        TaskServiceRecord record = new TaskServiceRecord(); record.setCheckinTime(LocalDateTime.now().minusHours(1)); serviceRecord(record);
        LambdaQueryChainWrapper<VolunteerServiceHours> hoursQuery = query();
        when(hours.lambdaQuery()).thenReturn(hoursQuery);
        LambdaQueryChainWrapper<FamilyBinding> familyQuery = query();
        when(bindings.lambdaQuery()).thenReturn(familyQuery);
        when(familyQuery.list()).thenReturn(List.of());
        assertEquals(200, controller.checkout(2L, "photo.jpg").getCode());
        assertEquals("WAIT_CONFIRM", task.getStatus()); assertEquals("WAIT_CONFIRM", assignment.getStatus());
        assertEquals("photo.jpg", record.getCheckoutPhoto()); assertTrue(record.getServiceDuration() >= 60);
        assertThrows(BusinessException.class, () -> controller.checkout(2L, null));
        verify(records, times(1)).saveOrUpdate(record);
        verify(volunteers, times(1)).update(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class));
        verify(hours, times(1)).saveOrUpdate(any(VolunteerServiceHours.class));
    }
    @Test void anomalyRequiresAnActiveSignedInService() {
        serviceRecord(null);
        assertNotEquals(200, controller.reportAnomaly(2L, "演示异常").getCode());
        verify(records, never()).updateById(any());
    }

    @Test void assistedVitalsBindTheTaskElderAndRunRiskDetection() {
        task.setElderId(7L);
        when(tasks.getById(3L)).thenReturn(task);
        when(vitals.save(any())).thenReturn(true);
        HealthVitalSigns input = new HealthVitalSigns();
        input.setId(999L); input.setElderId(999L); input.setOperatorId(999L);
        input.setType("BP"); input.setSystolic(181); input.setDiastolic(111);
        assertEquals(200, controller.assistVitals(2L, input).getCode());
        assertNull(input.getId()); assertEquals(7L, input.getElderId()); assertEquals(10L, input.getOperatorId());
        assertEquals("181/111", input.getValue());
        InOrder order = inOrder(vitals, monitor);
        order.verify(vitals).save(input); order.verify(monitor).checkBloodPressure(input);
    }

    @Test void failedVitalsSaveDoesNotCreateARiskRecord() {
        when(tasks.getById(3L)).thenReturn(task);
        HealthVitalSigns input = new HealthVitalSigns(); input.setType("HR"); input.setHeartRate(121);
        assertThrows(BusinessException.class, () -> controller.assistVitals(2L, input));
        verifyNoInteractions(monitor);
    }
}
