package com.closepf.comms.frontend.simulation;

import java.time.LocalDate;
import java.util.List;

/**
 * One line of the result, for one loan. {@code detail} says why: the strategy for a planned loan, the reason for a skipped
 * one, and what went wrong otherwise. {@code steps} are only filled for a planned loan.
 */
public record ResultRow(String loan, LocalDate anchorDate, String origin, OutcomeKind kind, String detail, List<PlannedStep> steps) {

    public ResultRow {
        steps = List.copyOf(steps);
    }
}
