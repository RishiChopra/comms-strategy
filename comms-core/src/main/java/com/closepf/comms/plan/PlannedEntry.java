package com.closepf.comms.plan;

import com.closepf.comms.strategy.ScheduledCommunication;

/** One communication planned for one loan, with the strategy that chose it. */
public record PlannedEntry(LoanReference loan, String strategyName, ScheduledCommunication scheduled) {
}
