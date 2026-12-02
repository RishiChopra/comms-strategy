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
 * communications only if every rule passes and the loan is not already planned for the same anchor date. Planned
 * entries are saved, so running again does not plan them twice. A candidate that fails unexpectedly is reported and
 * the run carries on with the next one.
 */
public record EligibilityRun(CandidateSource source, Planner planner, List<EligibilityRule> rules, EntryStore store) {

    public EligibilityRun {
        rules = List.copyOf(rules);
    }

    public EligibilityReport run() {
        List<PlannedEntry> planned = new ArrayList<>();
        List<SkippedCandidate> skipped = new ArrayList<>();
        List<Candidate> withoutStrategy = new ArrayList<>();
        List<FailedCandidate> failed = new ArrayList<>();
        try (Stream<Candidate> candidates = source.candidates()) {
            candidates.forEach(candidate -> {
                try {
                    Strategy strategy = planner.strategyFor(candidate);
                    Optional<String> reason = firstSkipReason(candidate);
                    if (reason.isPresent()) {
                        skipped.add(new SkippedCandidate(candidate, reason.get()));
                    } else if (store.alreadyPlanned(candidate)) {
                        skipped.add(new SkippedCandidate(candidate,
                                "already planned for anchor date " + candidate.anchorDate()));
                    } else {
                        List<PlannedEntry> entries = planner.plan(candidate, strategy);
                        store.save(candidate, entries);
                        planned.addAll(entries);
                    }
                } catch (NoApplicableStrategyException e) {
                    withoutStrategy.add(candidate);
                } catch (RuntimeException e) {
                    failed.add(new FailedCandidate(candidate, e.toString()));
                }
            });
        }
        return new EligibilityReport(planned, skipped, withoutStrategy, failed);
    }

    /** The first rule to refuse the candidate decides; later rules are not asked. */
    private Optional<String> firstSkipReason(Candidate candidate) {
        return rules.stream()
                .map(rule -> rule.skipReason(candidate))
                .flatMap(Optional::stream)
                .findFirst();
    }
}
