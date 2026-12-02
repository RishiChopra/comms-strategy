package com.closepf.comms.eligibility;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.NoApplicableStrategyException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Takes every candidate the process supplies and plans its communications. */
public record EligibilityRun(CandidateSource source, Planner planner) {

    public EligibilityReport run() {
        List<PlannedEntry> planned = new ArrayList<>();
        List<Candidate> withoutStrategy = new ArrayList<>();
        try (Stream<Candidate> candidates = source.candidates()) {
            candidates.forEach(candidate -> {
                try {
                    planned.addAll(planner.plan(candidate));
                } catch (NoApplicableStrategyException e) {
                    withoutStrategy.add(candidate);
                }
            });
        }
        return new EligibilityReport(planned, withoutStrategy);
    }
}
