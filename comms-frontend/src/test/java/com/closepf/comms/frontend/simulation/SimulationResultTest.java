package com.closepf.comms.frontend.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SimulationResultTest {

    private static ResultRow row(OutcomeKind kind) {
        return new ResultRow("1001/01", LocalDate.of(2026, 12, 1), "AUTOMATED_UNPAIDS", kind, "detail", List.of());
    }

    @Test
    void countsListEveryKindInOrderWithZeroWhenNoneHappened() {
        var result = new SimulationResult(List.of(row(OutcomeKind.PLANNED), row(OutcomeKind.SKIPPED), row(OutcomeKind.PLANNED)));

        Map<OutcomeKind, Long> expected = new LinkedHashMap<>();
        expected.put(OutcomeKind.PLANNED, 2L);
        expected.put(OutcomeKind.SKIPPED, 1L);
        expected.put(OutcomeKind.NO_STRATEGY, 0L);
        expected.put(OutcomeKind.FAILED, 0L);
        assertEquals(expected, result.counts());
        assertEquals(List.copyOf(expected.keySet()), List.copyOf(result.counts().keySet()));
    }
}
