package com.closepf.comms.plan;

import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.List;

/** Chooses the strategy for a candidate and plans every communication in its sequence, dated from the anchor. */
public record Planner(StrategyBook book) {

    /** @throws com.closepf.comms.strategy.NoApplicableStrategyException when no strategy fits the candidate */
    public List<PlannedEntry> plan(Candidate candidate) {
        Strategy strategy = book.select(candidate.attributes());
        return strategy.sequence().plan(candidate.anchorDate()).stream()
                .map(scheduled -> new PlannedEntry(candidate.loan(), strategy.name(), scheduled))
                .toList();
    }
}
