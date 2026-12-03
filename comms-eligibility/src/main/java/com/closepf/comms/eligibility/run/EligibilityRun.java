package com.closepf.comms.eligibility.run;

import com.closepf.comms.eligibility.planstore.PlanStore;
import com.closepf.comms.eligibility.planstore.PlanStore.SaveResult;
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
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Takes every candidate the process supplies: finds its strategy, applies the eligibility rules, and plans its
 * communications only if the loan is not already planned for the same anchor date and every rule passes. Planned
 * entries are saved in one guarded step, so running again, even at the same moment, does not plan them twice. A
 * candidate that fails unexpectedly is reported and the run carries on with the next one.
 */
public class EligibilityRun {

    private final CandidateSource source;
    private final Planner planner;
    private final List<EligibilityRule> rules;
    private final PlanStore store;

    public EligibilityRun(CandidateSource source, Planner planner, List<EligibilityRule> rules, PlanStore store) {
        if (source == null || planner == null || rules == null || store == null) {
            throw new IllegalArgumentException("An eligibility run needs a candidate source, a planner, rules (possibly none) and a plan store");
        }
        if (rules.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("An eligibility rule is missing from the list of rules");
        }
        this.source = source;
        this.planner = planner;
        this.rules = List.copyOf(rules);
        this.store = store;
    }

    /**
     * Handles every candidate the source supplies, reading them one at a time and closing the stream at the end. If the
     * source itself fails (for example the database goes away), the failure is thrown to the caller; whatever was already
     * planned stays saved and a rerun carries on from there.
     */
    public EligibilityReport run() {
        var outcomes = new ArrayList<CandidateOutcome>();
        try (Stream<Candidate> candidates = source.candidates()) {
            Iterator<Candidate> iterator = candidates.iterator();
            while (iterator.hasNext()) {
                outcomes.add(outcomeOf(iterator.next()));
            }
        }
        return new EligibilityReport(outcomes);
    }

    /**
     * The order is: strategy, then whether the loan is already planned (a cheap look before any rule is asked), then the
     * rules, then plan and save. The save itself is what guards against a second run planning the same loan, so a candidate
     * that lost that race is answered like one found already planned.
     */
    private CandidateOutcome outcomeOf(Candidate candidate) {
        try {
            Strategy strategy = planner.findStrategy(candidate);
            Optional<String> plannedUnder = store.plannedStrategy(candidate.loan(), candidate.anchorDate());
            if (plannedUnder.isPresent()) {
                return alreadyPlanned(candidate, strategy, plannedUnder.get());
            }
            Optional<String> reason = firstSkipReason(candidate);
            if (reason.isPresent()) {
                return new SkippedCandidate(candidate, reason.get());
            }
            List<PlannedEntry> entries = planner.plan(candidate, strategy);
            return switch (store.save(entries)) {
                case SaveResult.Saved saved -> new PlannedCandidate(candidate, entries);
                case SaveResult.AlreadyPlanned existing -> alreadyPlanned(candidate, strategy, existing.strategyName());
            };
        } catch (NoApplicableStrategyException e) {
            return new NoStrategyCandidate(candidate);
        } catch (RuntimeException e) {
            return new FailedCandidate(candidate, e);
        }
    }

    /**
     * Planned again under the same strategy is simply skipped. Planned under another strategy means one loan meets two
     * strategies for the same anchor date, which must not happen, so it is a failure.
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
