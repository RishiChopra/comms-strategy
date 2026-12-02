package com.closepf.comms.frontend.edit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NextInSeriesTest {

    @Test
    void aNumberAtTheEndCountsOn() {
        assertEquals("REP-3", NextInSeries.of("REP-2"));
        assertEquals("PL_REP_3", NextInSeries.of("PL_REP_2"));
        assertEquals("A10", NextInSeries.of("A9"));
    }

    @Test
    void zeroPaddingIsKept() {
        assertEquals("REP-10", NextInSeries.of("REP-09"));
        assertEquals("REP-003", NextInSeries.of("REP-002"));
    }

    @Test
    void aNameWithNoNumberAtTheEndGetsADashAndTwo() {
        assertEquals("FINAL-2", NextInSeries.of("FINAL"));
    }

    @Test
    void onlyTheNumberAtTheEndCountsNotOneInTheMiddle() {
        assertEquals("L1-REP-3", NextInSeries.of("L1-REP-2"));
    }
}
