package com.closepf.comms.plan;

import java.time.LocalDate;

/** A step with its date worked out: "send the day-30 letter on 3 February". */
public record PlannedStep(Step step, LocalDate dueDate) {}
