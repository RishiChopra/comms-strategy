package com.closepf.comms.frontend.simulation;

import com.closepf.comms.strategy.Channel;
import java.time.LocalDate;

/** One planned communication of a loan. It is overdue when its due date is before the simulation's today. */
public record PlannedStep(String code, Channel channel, LocalDate dueDate, boolean overdue) {
}
