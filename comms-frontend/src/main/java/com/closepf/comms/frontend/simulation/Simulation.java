package com.closepf.comms.frontend.simulation;

import com.closepf.comms.eligibility.entrystore.InMemoryEntryStore;
import com.closepf.comms.eligibility.outcome.CandidateOutcome;
import com.closepf.comms.eligibility.outcome.FailedCandidate;
import com.closepf.comms.eligibility.outcome.NoStrategyCandidate;
import com.closepf.comms.eligibility.outcome.PlannedCandidate;
import com.closepf.comms.eligibility.outcome.SkippedCandidate;
import com.closepf.comms.eligibility.rule.EligibilityRule;
import com.closepf.comms.eligibility.run.EligibilityRun;
import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.StrategyBook;
import java.time.LocalDate;
import java.util.List;
import java.util.TreeMap;

/**
 * Runs the real eligibility run over some loans, entirely in memory, and describes what happened to each one. Every run
 * starts with an empty entry store, so nothing carries over from one run to the next.
 */
public record Simulation(List<EligibilityRule> rules) {

    public Simulation {
        rules = List.copyOf(rules);
    }

    /**
     * Uses the strategies it is given, so the presenter's edited strategies can be tried without changing the configuration.
     * {@code today} only decides which planned steps are marked overdue; planning itself never looks at it.
     */
    public SimulationResult run(StrategyBook book, List<Candidate> candidates, LocalDate today) {
        var run = new EligibilityRun(candidates::stream, new Planner(book), rules, new InMemoryEntryStore());
        return new SimulationResult(run.run().outcomes().stream().map(outcome -> rowOf(outcome, today)).toList());
    }

    private static ResultRow rowOf(CandidateOutcome outcome, LocalDate today) {
        Candidate candidate = outcome.candidate();
        String loan = candidate.loan().loanNumber() + "/" + candidate.loan().loanSuffix();
        return switch (outcome) {
            case PlannedCandidate planned -> new ResultRow(loan, candidate.anchorDate(), candidate.origin(), OutcomeKind.PLANNED,
                    planned.entries().getFirst().strategyName(), stepsOf(planned.entries(), today));
            case SkippedCandidate skipped -> new ResultRow(loan, candidate.anchorDate(), candidate.origin(), OutcomeKind.SKIPPED,
                    skipped.reason(), List.of());
            case NoStrategyCandidate ignored -> new ResultRow(loan, candidate.anchorDate(), candidate.origin(), OutcomeKind.NO_STRATEGY,
                    "no strategy matches " + new TreeMap<>(candidate.attributes()), List.of());
            case FailedCandidate failed -> new ResultRow(loan, candidate.anchorDate(), candidate.origin(), OutcomeKind.FAILED,
                    failed.error(), List.of());
        };
    }

    private static List<PlannedStep> stepsOf(List<PlannedEntry> entries, LocalDate today) {
        return entries.stream()
                .map(entry -> new PlannedStep(entry.scheduled().communication().code(), entry.scheduled().communication().channel(),
                        entry.scheduled().dueDate(), entry.scheduled().dueDate().isBefore(today)))
                .toList();
    }
}
