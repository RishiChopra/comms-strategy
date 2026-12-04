package com.closepf.comms.arrears.eligibility;

import com.closepf.comms.eligibility.outcome.FailedCandidate;
import com.closepf.comms.eligibility.outcome.PlannedCandidate;
import com.closepf.comms.eligibility.run.EligibilityReport;
import com.closepf.comms.eligibility.run.EligibilityRun;
import com.closepf.comms.plan.Planner;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * One eligibility run for each active context, each with its own candidates, rules and store. A run logs each failed
 * candidate and the count per outcome. A context whose run fails does not stop the others; the job fails at the end.
 */
@Component
class ArrearsEligibilityJob implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ArrearsEligibilityJob.class);

    private final List<ArrearsContext> activeContexts;
    private final Planner planner;
    private final PlanStores planStores;

    ArrearsEligibilityJob(ArrearsSettings settings, List<ArrearsContext> contexts, Planner planner, PlanStores planStores) {
        if (settings.activeContexts().isEmpty()) {
            throw new IllegalStateException("No context is active: set arrears.active-contexts");
        }
        this.activeContexts = settings.activeContexts().stream().map(name -> find(name, contexts)).toList();
        this.planner = planner;
        this.planStores = planStores;
    }

    private static ArrearsContext find(String name, List<ArrearsContext> contexts) {
        return contexts.stream()
                .filter(context -> context.name().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No eligibility is built for context " + name));
    }

    @Override
    public void run(ApplicationArguments args) {
        var failedContexts = new ArrayList<String>();
        for (ArrearsContext context : activeContexts) {
            try {
                runFor(context);
            } catch (RuntimeException e) {
                log.error("Arrears eligibility run for {} failed", context.name(), e);
                failedContexts.add(context.name());
            }
        }
        if (!failedContexts.isEmpty()) {
            throw new IllegalStateException("Arrears eligibility failed for " + String.join(", ", failedContexts));
        }
    }

    private void runFor(ArrearsContext context) {
        EligibilityReport report = new EligibilityRun(context.source(), planner, context.rules(),
                planStores.forContext(context.name())).run();
        report.failed().forEach(ArrearsEligibilityJob::logFailure);
        long planned = report.outcomes().stream().filter(PlannedCandidate.class::isInstance).count();
        log.info("Arrears eligibility run for {}: {} candidates: {} planned ({} communications), {} skipped, {} without a strategy, {} failed",
                context.name(), report.outcomes().size(), planned, report.plannedEntries().size(), report.skipped().size(),
                report.withoutStrategy().size(), report.failed().size());
    }

    private static void logFailure(FailedCandidate failed) {
        var candidate = failed.candidate();
        log.error("Failed: loan {}-{}, anchor date {}", candidate.loan().loanNumber(), candidate.loan().loanSuffix(),
                candidate.anchorDate(), failed.cause());
    }
}
