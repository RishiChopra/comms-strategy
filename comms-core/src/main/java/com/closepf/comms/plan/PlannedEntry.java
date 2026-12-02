package com.closepf.comms.plan;

import com.closepf.comms.strategy.ScheduledCommunication;

/** One communication planned for one loan, with the strategy that chose it. */
public record PlannedEntry(String loanId, String strategyName, ScheduledCommunication scheduled) {
}
