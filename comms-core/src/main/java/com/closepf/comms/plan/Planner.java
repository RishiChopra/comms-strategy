package com.closepf.comms.plan;

import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.List;

/** Finds the strategy for a candidate, then plans every communication in its sequence, dated from the anchor date. */
public class Planner {

    private final StrategyBook book;

    public Planner(StrategyBook book) {
        if (book == null) {
            throw new IllegalArgumentException("A planner needs a strategy book");
        }
        this.book = book;
    }

    /** @throws com.closepf.comms.strategy.NoApplicableStrategyException when no strategy fits the candidate */
    public Strategy findStrategy(Candidate candidate) {
        return book.select(candidate.attributes());
    }

    public List<PlannedEntry> plan(Candidate candidate, Strategy strategy) {
        return strategy.sequence().plan(candidate.anchorDate()).stream()
                .map(scheduled -> new PlannedEntry(candidate.loan(), candidate.anchorDate(), candidate.origin(), strategy.name(), scheduled))
                .toList();
    }
}
