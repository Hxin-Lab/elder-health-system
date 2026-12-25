package com.elder.health.service;

import com.elder.health.entity.HealthVitalSigns;
import com.elder.health.mapper.HealthVitalSignsMapper;
import com.elder.health.service.impl.HealthVitalSignsServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HealthVitalSignsServiceTest {
    @Mock HealthVitalSignsMapper mapper;
    HealthVitalSignsServiceImpl service = new HealthVitalSignsServiceImpl();
    @BeforeEach void wireMapper() { ReflectionTestUtils.setField(service, "baseMapper", mapper); }

    @Test void newElderWithoutMeasurementsReturnsNoRecord() {
        assertNull(service.findLatestByElderIdAndType(7L, "BP"));
    }
    @Test void legacyRecordWithoutTimestampsDoesNotThrow() {
        HealthVitalSigns record = new HealthVitalSigns();
        when(mapper.selectOne(any())).thenReturn(record);
        assertFalse(service.findLatestByElderIdAndType(7L, "BP").getIsTodayUse());
    }
    @Test void backfilledMeasurementDoesNotBlockTodaysEntry() {
        HealthVitalSigns record = new HealthVitalSigns();
        record.setRecordedAt(LocalDate.now().minusDays(1).atStartOfDay());
        record.setCreatedAt(LocalDate.now().atStartOfDay());
        when(mapper.selectOne(any())).thenReturn(record);
        assertFalse(service.findLatestByElderIdAndType(7L, "BP").getIsTodayUse());
    }
    @Test void measurementAtMidnightCountsAsToday() {
        HealthVitalSigns record = new HealthVitalSigns();
        record.setRecordedAt(LocalDate.now().atStartOfDay());
        when(mapper.selectOne(any())).thenReturn(record);
        assertTrue(service.findLatestByElderIdAndType(7L, "BP").getIsTodayUse());
    }
}
