package com.closepf.comms.strategy;

import java.time.LocalDate;

/** A communication with its date worked out: "send the day-30 letter on 3 February". */
public record ScheduledCommunication(Communication communication, LocalDate dueDate) {}
