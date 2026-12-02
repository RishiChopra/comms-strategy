package com.closepf.comms.eligibility.run;

import com.closepf.comms.eligibility.entrystore.EntryStore;
import com.closepf.comms.eligibility.outcome.CandidateOutcome;
import com.closepf.comms.eligibility.outcome.FailedCandidate;
import com.closepf.comms.eligibility.outcome.NoStrategyCandidate;
import com.closepf.comms.eligibility.outcome.PlannedCandidate;
import com.closepf.comms.eligibility.outcome.SkippedCandidate;
import com.closepf.comms.eligibility.rule.EligibilityRule;
import com.closepf.comms.eligibility.source.CandidateSource;
import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.NoApplicableStrategyException;
import com.closepf.comms.strategy.Strategy;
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
        try (Stream<Candidate> candidates = source.candidates()) {
            return new EligibilityReport(candidates.map(this::outcomeOf).toList());
        }
    }

    private CandidateOutcome outcomeOf(Candidate candidate) {
        try {
            Strategy strategy = planner.strategyFor(candidate);
            Optional<String> reason = firstSkipReason(candidate);
            if (reason.isPresent()) {
                return new SkippedCandidate(candidate, reason.get());
            }
            if (store.alreadyPlanned(candidate)) {
                return new SkippedCandidate(candidate, "already planned for anchor date " + candidate.anchorDate());
            }
            List<PlannedEntry> entries = planner.plan(candidate, strategy);
            store.save(candidate, entries);
            return new PlannedCandidate(candidate, entries);
        } catch (NoApplicableStrategyException e) {
            return new NoStrategyCandidate(candidate);
        } catch (RuntimeException e) {
            return new FailedCandidate(candidate, e.toString());
        }
    }

    /** The first rule to refuse the candidate decides; later rules are not asked. */
    private Optional<String> firstSkipReason(Candidate candidate) {
        return rules.stream()
                .map(rule -> rule.skipReason(candidate))
                .flatMap(Optional::stream)
                .findFirst();
    }
}
