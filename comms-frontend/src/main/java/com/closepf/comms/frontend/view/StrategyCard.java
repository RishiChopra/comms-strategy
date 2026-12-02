package com.closepf.comms.frontend.view;

import java.util.List;

/** What the page shows for one strategy: its name, when it applies, and its communications in order. */
public record StrategyCard(String name, List<Condition> conditions, List<TimelineStep> steps) {

    public StrategyCard {
        conditions = List.copyOf(conditions);
        steps = List.copyOf(steps);
    }
}
