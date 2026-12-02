package com.closepf.comms.frontend.edit;

import java.util.List;

/**
 * Everything typed on the strategies page, one entry per strategy in the order of the book. A strategy or a
 * communication that has no entry keeps its configured values, so an empty set of edits changes nothing.
 */
public record StrategyEdits(List<StrategyEdit> strategies) {

    public StrategyEdits {
        strategies = strategies == null ? List.of() : List.copyOf(strategies);
    }

    public static StrategyEdits none() {
        return new StrategyEdits(List.of());
    }
}
