package com.closepf.comms.arrears.eligibility;

import com.closepf.comms.eligibility.outcome.FailedCandidate;
import com.closepf.comms.eligibility.outcome.PlannedCandidate;
import com.closepf.comms.eligibility.run.EligibilityReport;
import com.closepf.comms.eligibility.run.EligibilityRun;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** One eligibility run, then a log of each failed candidate and the count per outcome. */
@Component
class ArrearsEligibilityJob implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ArrearsEligibilityJob.class);

    private final EligibilityRun eligibilityRun;

    ArrearsEligibilityJob(EligibilityRun eligibilityRun) {
        this.eligibilityRun = eligibilityRun;
    }

    @Override
    public void run(ApplicationArguments args) {
        EligibilityReport report = eligibilityRun.run();
        report.failed().forEach(ArrearsEligibilityJob::logFailure);
        long planned = report.outcomes().stream().filter(PlannedCandidate.class::isInstance).count();
        log.info("Arrears eligibility run: {} candidates: {} planned ({} communications), {} skipped, {} without a strategy, {} failed",
                report.outcomes().size(), planned, report.plannedEntries().size(), report.skipped().size(),
                report.withoutStrategy().size(), report.failed().size());
    }

    private static void logFailure(FailedCandidate failed) {
        var candidate = failed.candidate();
        log.error("Failed: loan {}/{}, anchor date {}", candidate.loan().loanNumber(), candidate.loan().loanSuffix(),
                candidate.anchorDate(), failed.cause());
    }
}
