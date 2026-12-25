package com.elder.health.controller.volunteer;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.elder.health.common.result.RecordPage;
import com.elder.health.entity.*;
import com.elder.health.security.UserPrincipal;
import com.elder.health.service.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
class VolunteerHoursControllerTest {
    @Mock VolunteerInfoService volunteers;
    @Mock TaskServiceRecordService records;
    @Mock TaskAssignmentService assignments;
    @Mock ServiceTaskService tasks;
    @Mock SysUserService users;
    @Mock ElderInfoService elders;
    @Mock ServiceEvaluationService evaluations;
    @InjectMocks VolunteerHoursController controller;

    @AfterEach void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @CsvSource({"SHOPPING,ERRAND", "ERRAND,SHOPPING", "ESCORT,ACCOMPANY", "ACCOMPANY,ESCORT", "CLEAN,CLEANING"})
    void serviceFilterIncludesHistoricalAndCurrentCodesBeforePagination(String current, String historical) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UserPrincipal(1L, "19900000001", "VOLUNTEER"), null));
        VolunteerInfo volunteer = new VolunteerInfo(); volunteer.setId(2L);
        when(volunteers.findByUserId(1L)).thenReturn(volunteer);
        LambdaQueryChainWrapper<TaskAssignment> assignmentQuery = query();
        when(assignments.lambdaQuery()).thenReturn(assignmentQuery);
        when(records.lambdaQuery()).thenReturn(query());
        when(evaluations.lambdaQuery()).thenReturn(query());
        List<TaskAssignment> completed = java.util.stream.LongStream.rangeClosed(1, 3).mapToObj(id -> {
            TaskAssignment assignment = new TaskAssignment();
            assignment.setId(id); assignment.setTaskId(id); return assignment;
        }).toList();
        when(assignmentQuery.list()).thenReturn(completed);
        String[] types = {current, historical, "OTHER"};
        for (int i = 0; i < types.length; i++) {
            ServiceTask task = new ServiceTask(); task.setId((long) i + 1); task.setServiceType(types[i]);
            when(tasks.getById((long) i + 1)).thenReturn(task);
        }
        var response = controller.getMyHours(null, 2, 1, null, current);
        assertEquals(200, response.getCode());
        RecordPage<?> result = (RecordPage<?>) response.getData();
        assertEquals(2, result.total());
        assertEquals(1, result.records().size());
    }
}
