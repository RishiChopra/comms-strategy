package com.closepf.comms.strategy;

import java.time.LocalDate;

/** A communication with its date worked out: "send the day-6 reminder letter on 7 December". */
public record ScheduledCommunication(Communication communication, LocalDate dueDate) {

    public ScheduledCommunication {
        if (communication == null || dueDate == null) {
            throw new IllegalArgumentException("A scheduled communication needs a communication and a due date");
        }
    }
}
