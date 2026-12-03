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
 * communications only if the loan is not already planned for the same anchor date and every rule passes. Planned
 * entries are saved in one guarded step, so running again, even at the same moment, does not plan them twice. A
 * candidate that fails unexpectedly is reported and the run carries on with the next one.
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

    /**
     * The order is: strategy, then whether the loan is already planned (a cheap look before any rule is asked), then the
     * rules, then plan and save. The save itself is what guards against a second run planning the same loan, so a candidate
     * that lost that race is answered like one found already planned.
     */
    private CandidateOutcome outcomeOf(Candidate candidate) {
        try {
            Strategy strategy = planner.findStrategy(candidate);
            Optional<String> plannedUnder = store.plannedStrategy(candidate);
            if (plannedUnder.isPresent()) {
                return alreadyPlanned(candidate, strategy, plannedUnder.get());
            }
            Optional<String> reason = firstSkipReason(candidate);
            if (reason.isPresent()) {
                return new SkippedCandidate(candidate, reason.get());
            }
            List<PlannedEntry> entries = planner.plan(candidate, strategy);
            return store.saveUnlessPlanned(candidate, entries)
                    .<CandidateOutcome>map(existing -> alreadyPlanned(candidate, strategy, existing))
                    .orElseGet(() -> new PlannedCandidate(candidate, entries));
        } catch (NoApplicableStrategyException e) {
            return new NoStrategyCandidate(candidate);
        } catch (RuntimeException e) {
            return new FailedCandidate(candidate, e);
        }
    }

    /**
     * Planned again under the same strategy is simply skipped. Planned under another strategy means one loan meets two
     * strategies for the same anchor date, which must not happen, so it is a failure that raises the alert.
     */
    private static CandidateOutcome alreadyPlanned(Candidate candidate, Strategy strategy, String plannedUnder) {
        if (plannedUnder.equals(strategy.name())) {
            return new SkippedCandidate(candidate, "already planned for anchor date " + candidate.anchorDate());
        }
        return new FailedCandidate(candidate, new IllegalStateException("loan " + candidate.loan().loanNumber() + "/"
                + candidate.loan().loanSuffix() + " is already planned for anchor date " + candidate.anchorDate()
                + " under strategy '" + plannedUnder + "' but now meets strategy '" + strategy.name()
                + "'; a loan must meet one strategy"));
    }

    /** The first rule to refuse the candidate decides; later rules are not asked. */
    private Optional<String> firstSkipReason(Candidate candidate) {
        return rules.stream()
                .map(rule -> rule.skipReason(candidate))
                .flatMap(Optional::stream)
                .findFirst();
    }
}
