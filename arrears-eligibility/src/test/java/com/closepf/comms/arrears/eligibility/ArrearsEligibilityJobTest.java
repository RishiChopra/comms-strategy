package com.closepf.comms.arrears.eligibility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.closepf.comms.eligibility.rule.EligibilityRule;
import com.closepf.comms.eligibility.source.CandidateSource;
import com.closepf.comms.persistence.InMemoryPlanStore;
import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.Pathways;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class ArrearsEligibilityJobTest {

    private final Planner planner = new Planner(Pathways.BOOK);

    private final Map<String, InMemoryPlanStore> stores = new HashMap<>();

    private static Candidate candidate(String context, String loanNumber, String scenario) {
        return new Candidate(new LoanReference(loanNumber, "01"), LocalDate.of(2026, 12, 1), "AUTOMATED_UNPAIDS",
                Map.of("context", context, "scenario", scenario, "customer-type", "NON_DIGITAL"));
    }

    private static ArrearsContext context(String name, CandidateSource source, EligibilityRule... rules) {
        return new ArrearsContext(name, source, List.of(rules));
    }

    private InMemoryPlanStore store(String context) {
        return stores.computeIfAbsent(context, name -> new InMemoryPlanStore());
    }

    private ArrearsEligibilityJob job(List<String> active, ArrearsContext... contexts) {
        return new ArrearsEligibilityJob(new ArrearsSettings(active), List.of(contexts), planner, this::store);
    }

    private List<PlannedEntry> planOf(Candidate candidate) {
        return planner.plan(candidate, planner.findStrategy(candidate));
    }

    private static void run(ArrearsEligibilityJob job) {
        job.run(new DefaultApplicationArguments());
    }

    @Test
    void logsTheCountPerOutcomeAndEachFailedLoanWithoutFailingTheJob(CapturedOutput output) {
        var candidates = List.of(
                candidate("PL", "5000012232", "REPRESENTATION"),
                candidate("PL", "5000012232", "REPRESENTATION"),
                candidate("PL", "5000012233", "SOMETHING_NEW"),
                candidate("PL", "5000012232", "TECHNICAL_DEFAULT"));

        run(job(List.of("PL"), context("PL", candidates::stream)));

        assertTrue(output.getOut().contains("Failed: loan 5000012232-01, anchor date 2026-12-01"));
        assertTrue(output.getOut().contains("Arrears eligibility run for PL: 4 candidates: 1 planned (11 communications),"
                + " 1 skipped, 1 without a strategy, 1 failed"));
    }

    @Test
    void eachActiveContextRunsWithItsOwnCandidatesRulesAndStore(CapturedOutput output) {
        var accepted = candidate("PL", "5000012232", "REPRESENTATION");
        var vulnerable = candidate("PL", "5000012233", "REPRESENTATION");
        var commercial = candidate("CL", "5000012233", "REPRESENTATION");
        EligibilityRule notVulnerable = c -> c.loan().loanNumber().equals("5000012233")
                ? Optional.of("customer is vulnerable") : Optional.empty();

        run(job(List.of("PL", "CL"),
                context("PL", () -> Stream.of(accepted, vulnerable), notVulnerable),
                context("CL", () -> Stream.of(commercial))));

        assertEquals(planOf(accepted), store("PL").saved());
        assertEquals(List.of(), store("CL").saved());
        assertTrue(output.getOut().contains("Arrears eligibility run for PL: 2 candidates: 1 planned (11 communications),"
                + " 1 skipped, 0 without a strategy, 0 failed"));
        assertTrue(output.getOut().contains("Arrears eligibility run for CL: 1 candidates: 0 planned (0 communications),"
                + " 0 skipped, 1 without a strategy, 0 failed"));
    }

    @Test
    void aContextThatIsNotActiveIsNotRun() {
        var accepted = candidate("PL", "5000012232", "REPRESENTATION");
        CandidateSource mustNotBeAsked = () -> {
            throw new IllegalStateException("CL is not active");
        };

        run(job(List.of("PL"), context("PL", () -> Stream.of(accepted)), context("CL", mustNotBeAsked)));

        assertEquals(planOf(accepted), store("PL").saved());
    }

    @Test
    void aFailingContextDoesNotStopTheOthersAndThenFailsTheJob() {
        var pl = candidate("PL", "5000012232", "REPRESENTATION");
        CandidateSource unavailable = () -> {
            throw new IllegalStateException("database unavailable");
        };
        var job = job(List.of("CL", "PL"),
                context("CL", unavailable), context("PL", () -> Stream.of(pl)));

        var failure = assertThrows(IllegalStateException.class, () -> run(job));

        assertEquals("Arrears eligibility failed for CL", failure.getMessage());
        assertEquals(planOf(pl), store("PL").saved());
    }

    @Test
    void anActiveContextWithNothingBuiltForItStopsStartup() {
        var failure = assertThrows(IllegalStateException.class,
                () -> job(List.of("PL", "CL"), context("PL", Stream::empty)));

        assertEquals("No eligibility is built for context CL", failure.getMessage());
    }

    @Test
    void noActiveContextStopsStartup() {
        var failure = assertThrows(IllegalStateException.class, () -> job(List.of(), context("PL", Stream::empty)));

        assertEquals("No context is active: set arrears.active-contexts", failure.getMessage());
    }
}
