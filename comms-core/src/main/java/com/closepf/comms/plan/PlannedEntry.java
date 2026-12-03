package com.closepf.comms.plan;

import com.closepf.comms.strategy.ScheduledCommunication;

/** One communication planned for one loan, with the strategy that chose it. */
public record PlannedEntry(LoanReference loan, String strategyName, ScheduledCommunication scheduled) {

    public PlannedEntry {
        if (loan == null || strategyName == null || strategyName.isBlank() || scheduled == null) {
            throw new IllegalArgumentException("A planned entry needs a loan, a strategy name and a scheduled communication");
        }
    }
}
