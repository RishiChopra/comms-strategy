package com.closepf.comms.plan;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

/**
 * The ordered steps of one communication sequence, such as letters on day 30, 60 and 90.
 * Its one job is to turn an anchor date (the unpaid date, the loan cancelled date) into dated steps.
 */
public record Sequence(List<Step> steps) {

    public Sequence {
        steps = List.copyOf(steps);
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("A sequence needs at least one step");
        }
        var codes = new HashSet<String>();
        int previousDay = -1;
        for (Step step : steps) {
            if (!codes.add(step.code())) {
                throw new IllegalArgumentException("Step code used twice: " + step.code());
            }
            if (step.day() <= previousDay) {
                throw new IllegalArgumentException("Step " + step.code() + " must come on a later day than the step before it");
            }
            previousDay = step.day();
        }
    }

    /** Each step falls {@code day} calendar days after the anchor. */
    public List<PlannedStep> plan(LocalDate anchor) {
        return steps.stream().map(step -> new PlannedStep(step, anchor.plusDays(step.day()))).toList();
    }
}
