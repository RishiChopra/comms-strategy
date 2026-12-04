package com.closepf.comms.frontend.simulation;

import com.closepf.comms.strategy.Channel;
import java.time.LocalDate;

/** One planned communication of a loan: which one, how it is sent, and the day it is due. */
public record PlannedStep(String code, Channel channel, LocalDate dueDate) {
}
