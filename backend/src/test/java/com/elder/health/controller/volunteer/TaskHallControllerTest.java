package com.elder.health.controller.volunteer;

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
import java.time.LocalDateTime;

import static com.elder.health.support.QueryMocks.query;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskHallControllerTest {
    @Mock ServiceTaskService tasks;
    @Mock TaskAssignmentService assignments;
    @Mock VolunteerInfoService volunteers;
    @Mock ChatMessageService messages;
    @Mock ElderInfoService elders;
    @Mock SysUserService users;
    @Mock TaskServiceRecordService records;
    @Mock ServiceEvaluationService evaluations;
    @InjectMocks TaskHallController controller;
    TaskAssignment assignment;
    ServiceTask task;

    @BeforeEach void login() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(new UserPrincipal(10L, "demo", "VOLUNTEER"), null));
        VolunteerInfo volunteer = new VolunteerInfo(); volunteer.setId(9L);
        when(volunteers.findByUserId(10L)).thenReturn(volunteer);
    }
    @AfterEach void logout() { SecurityContextHolder.clearContext(); }
    @Test void settlementPhaseQueriesAllThreeWaitingStates() {
        var builder = new org.apache.ibatis.builder.MapperBuilderAssistant(
                new com.baomidou.mybatisplus.core.MybatisConfiguration(), "test");
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(builder, TaskAssignment.class);
        when(assignments.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class))).thenAnswer(call -> {
            var wrapper = (com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<TaskAssignment>) call.getArgument(0);
            wrapper.getSqlSegment();
            var values = wrapper.getParamNameValuePairs().values();
            assertTrue(values.containsAll(java.util.List.of("WAIT_CONFIRM", "WAIT_PAY", "WAIT_SETTLE")));
            assertFalse(values.contains("SETTLEMENT"));
            return java.util.List.of();
        });
        assertEquals(200, controller.listMyTasks(null, 1, 12, "SETTLEMENT").getCode());
    }
    @Test void publicTaskListReturnsRequestedPageAndFullTotal() {
        volunteers.findByUserId(10L).setCommunityId(7L);
        ServiceTask first = new ServiceTask(); first.setId(1L);
        ServiceTask second = new ServiceTask(); second.setId(2L);
        ServiceTask third = new ServiceTask(); third.setId(3L);
        when(tasks.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class)))
                .thenReturn(java.util.List.of(first, second, third));
        var page = controller.listAvailableTasks("PUBLIC", 2, 2).getData();
        assertEquals(3, page.total());
        assertEquals(java.util.List.of(third), page.records());
    }
    @Test void emptyDirectAndPersonalListsStillReturnPageObjects() {
        volunteers.findByUserId(10L).setCommunityId(7L);
        LambdaQueryChainWrapper<TaskAssignment> query = query();
        when(assignments.lambdaQuery()).thenReturn(query);
        when(query.list()).thenReturn(java.util.List.of());
        var direct = controller.listAvailableTasks("DIRECT", 1, 12).getData();
        assertEquals(0, direct.total()); assertTrue(direct.records().isEmpty());
        when(assignments.list(any(com.baomidou.mybatisplus.core.conditions.Wrapper.class)))
                .thenReturn(java.util.List.of());
        var personal = controller.listMyTasks("IN_PROGRESS", 1, 12, null).getData();
        assertEquals(0, personal.total()); assertTrue(personal.records().isEmpty());
    }
    void activeTask(TaskServiceRecord record) {
        LambdaQueryChainWrapper<TaskAssignment> aq = query(); when(assignments.lambdaQuery()).thenReturn(aq);
        assignment = new TaskAssignment(); assignment.setId(2L); assignment.setTaskId(3L); assignment.setVolunteerId(9L); assignment.setStatus("IN_PROGRESS");
        when(aq.one()).thenReturn(assignment);
        LambdaQueryChainWrapper<ServiceTask> tq = query(); when(tasks.lambdaQuery()).thenReturn(tq);
        task = new ServiceTask(); task.setId(3L); task.setStatus("IN_PROGRESS"); when(tq.one()).thenReturn(task);
        LambdaQueryChainWrapper<TaskServiceRecord> rq = query(); when(records.lambdaQuery()).thenReturn(rq); when(rq.one()).thenReturn(record);
    }
    @Test void cannotCancelWithoutAnActiveOwnAssignment() {
        LambdaQueryChainWrapper<TaskAssignment> aq = query(); when(assignments.lambdaQuery()).thenReturn(aq);
        assertEquals(409, controller.cancelTask(3L).getCode()); verifyNoInteractions(tasks, records);
    }
    @Test void signedInServiceCannotBeCancelled() {
        TaskServiceRecord record = new TaskServiceRecord(); record.setCheckinTime(LocalDateTime.now()); activeTask(record);
        assertEquals(409, controller.cancelTask(3L).getCode());
        verify(assignments, never()).updateById(any()); verify(tasks, never()).updateById(any());
    }
    @Test void withdrawalReopensTheEldersRequest() {
        activeTask(null); when(assignments.updateById(any())).thenReturn(true); when(tasks.updateById(any())).thenReturn(true);
        assertEquals(200, controller.cancelTask(3L).getCode());
        assertEquals("CANCELLED", assignment.getStatus()); assertEquals("PENDING", task.getStatus()); assertEquals("PUBLIC", task.getTaskSource());
    }
}
