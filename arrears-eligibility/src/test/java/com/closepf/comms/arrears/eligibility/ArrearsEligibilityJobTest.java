package com.closepf.comms.arrears.eligibility;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.closepf.comms.eligibility.run.EligibilityRun;
import com.closepf.comms.eligibility.source.CandidateSource;
import com.closepf.comms.persistence.InMemoryPlanStore;
import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.Pathways;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class ArrearsEligibilityJobTest {

    private static Candidate candidate(String loanNumber, String scenario) {
        return new Candidate(new LoanReference(loanNumber, "01"), LocalDate.of(2026, 12, 1), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", scenario, "customer-type", "NON_DIGITAL"));
    }

    private static ArrearsEligibilityJob job(CandidateSource source) {
        return new ArrearsEligibilityJob(
                new EligibilityRun(source, new Planner(Pathways.BOOK), List.of(), new InMemoryPlanStore()));
    }

    @Test
    void logsTheCountPerOutcomeAndEachFailedLoanWithoutFailingTheJob(CapturedOutput output) {
        var candidates = List.of(
                candidate("5000012232", "REPRESENTATION"),
                candidate("5000012232", "REPRESENTATION"),
                candidate("5000012233", "SOMETHING_NEW"),
                candidate("5000012232", "TECHNICAL_DEFAULT"));

        job(candidates::stream).run(new DefaultApplicationArguments());

        assertTrue(output.getOut().contains("Failed: loan 5000012232/01, anchor date 2026-12-01"));
        assertTrue(output.getOut().contains(
                "Arrears eligibility run: 4 candidates: 1 planned (11 communications), 1 skipped, 1 without a strategy, 1 failed"));
    }

    @Test
    void aFailingCandidateSourceFailsTheJob() {
        var failure = new IllegalStateException("database unavailable");
        CandidateSource source = () -> Stream.generate(() -> {
            throw failure;
        });

        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> job(source).run(new DefaultApplicationArguments())));
    }
}
