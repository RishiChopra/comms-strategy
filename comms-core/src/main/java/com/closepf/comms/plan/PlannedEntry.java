package com.closepf.comms.plan;

import com.closepf.comms.strategy.ScheduledCommunication;
import java.time.LocalDate;

/**
 * One communication planned for one loan: what is to be sent and when, with the strategy that chose it and the anchor date
 * and origin of the candidate it was planned for. It carries all of that so one entry is exactly one stored row.
 */
public record PlannedEntry(LoanReference loan, LocalDate anchorDate, String origin, String strategyName, ScheduledCommunication scheduled) {

    public PlannedEntry {
        if (loan == null || anchorDate == null || origin == null || origin.isBlank()
                || strategyName == null || strategyName.isBlank() || scheduled == null) {
            throw new IllegalArgumentException("A planned entry needs a loan, an anchor date, an origin, a strategy name and a scheduled communication");
        }
    }
}
