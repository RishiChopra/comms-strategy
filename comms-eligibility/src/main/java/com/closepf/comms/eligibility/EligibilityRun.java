package com.closepf.comms.eligibility;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.NoApplicableStrategyException;
import com.closepf.comms.strategy.Strategy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Takes every candidate the process supplies: finds its strategy, applies the eligibility rules, and plans its
 * communications only if every rule passes.
 */
public record EligibilityRun(CandidateSource source, Planner planner, List<EligibilityRule> rules) {

    public EligibilityRun {
        rules = List.copyOf(rules);
    }

    public EligibilityReport run() {
        List<PlannedEntry> planned = new ArrayList<>();
        List<SkippedCandidate> skipped = new ArrayList<>();
        List<Candidate> withoutStrategy = new ArrayList<>();
        try (Stream<Candidate> candidates = source.candidates()) {
            candidates.forEach(candidate -> {
                try {
                    Strategy strategy = planner.strategyFor(candidate);
                    Optional<String> reason = firstSkipReason(candidate);
                    if (reason.isPresent()) {
                        skipped.add(new SkippedCandidate(candidate, reason.get()));
                    } else {
                        planned.addAll(planner.plan(candidate, strategy));
                    }
                } catch (NoApplicableStrategyException e) {
                    withoutStrategy.add(candidate);
                }
            });
        }
        return new EligibilityReport(planned, skipped, withoutStrategy);
    }

    /** The first rule to refuse the candidate decides; later rules are not asked. */
    private Optional<String> firstSkipReason(Candidate candidate) {
        return rules.stream()
                .map(rule -> rule.skipReason(candidate))
                .flatMap(Optional::stream)
                .findFirst();
    }
}
