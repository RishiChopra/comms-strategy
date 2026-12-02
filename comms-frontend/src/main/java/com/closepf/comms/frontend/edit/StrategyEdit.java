package com.closepf.comms.frontend.edit;

import java.util.List;

/** The typed values for the communications of one strategy, in the order of its sequence. */
public record StrategyEdit(List<StepEdit> steps) {

    public StrategyEdit {
        steps = steps == null ? List.of() : List.copyOf(steps);
    }
}
