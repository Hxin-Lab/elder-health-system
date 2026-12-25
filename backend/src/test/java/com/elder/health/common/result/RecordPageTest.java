package com.elder.health.common.result;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RecordPageTest {
    @Test void secondPageKeepsTotalAndReturnsOnlyItsRows() {
        RecordPage<Integer> result = RecordPage.from(List.of(1, 2, 3, 4, 5), 2, 2);
        assertEquals(List.of(3, 4), result.records());
        assertEquals(5, result.total());
    }

    @Test void handlesEmptyOutOfRangeAndInvalidPageSizes() {
        assertTrue(RecordPage.from(List.of(1), Integer.MAX_VALUE, 100).records().isEmpty());
        assertTrue(RecordPage.from(List.of(), 1, 10).records().isEmpty());
        assertEquals(List.of(1), RecordPage.from(List.of(1, 2), 0, 0).records());
    }
}
