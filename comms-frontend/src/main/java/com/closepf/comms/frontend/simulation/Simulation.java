package com.closepf.comms.frontend.simulation;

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

    /** Uses the strategies it is given, so other strategies can be tried without changing the configuration. */
    public SimulationResult run(StrategyBook book, List<Candidate> candidates) {
        var run = new EligibilityRun(candidates::stream, new Planner(book), rules, new SimulationPlanStore());
        return new SimulationResult(run.run().outcomes().stream().map(Simulation::rowOf).toList());
    }

    private static ResultRow rowOf(CandidateOutcome outcome) {
        Candidate candidate = outcome.candidate();
        String loan = candidate.loan().loanNumber() + "/" + candidate.loan().loanSuffix();
        return switch (outcome) {
            case PlannedCandidate planned -> new ResultRow(loan, candidate.anchorDate(), candidate.origin(), OutcomeKind.PLANNED,
                    planned.entries().getFirst().strategyName(), stepsOf(planned.entries()));
            case SkippedCandidate skipped -> new ResultRow(loan, candidate.anchorDate(), candidate.origin(), OutcomeKind.SKIPPED,
                    skipped.reason(), List.of());
            case NoStrategyCandidate ignored -> new ResultRow(loan, candidate.anchorDate(), candidate.origin(), OutcomeKind.NO_STRATEGY,
                    "no strategy matches " + new TreeMap<>(candidate.attributes()), List.of());
            case FailedCandidate failed -> new ResultRow(loan, candidate.anchorDate(), candidate.origin(), OutcomeKind.FAILED,
                    failed.error(), List.of());
        };
    }

    private static List<PlannedStep> stepsOf(List<PlannedEntry> entries) {
        return entries.stream()
                .map(entry -> new PlannedStep(entry.scheduled().communication().code(), entry.scheduled().communication().channel(),
                        entry.scheduled().dueDate()))
                .toList();
    }
}
