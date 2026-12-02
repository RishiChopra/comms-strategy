package com.closepf.comms.eligibility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class EligibilityRunTest {

    private static final LocalDate ANCHOR = LocalDate.of(2026, 12, 1);

    private final Planner planner = new Planner(new StrategyBook(List.of(
            new Strategy("representation",
                    new Criteria(Map.of("context", "PL", "scenario", "REPRESENTATION")),
                    new Sequence(List.of(
                            new Communication("REP-1", Channel.LETTER, 3, "T1"),
                            new Communication("REP-2", Channel.LETTER, 10, "T2")))))));

    private static Candidate candidate(String loanNumber, String scenario) {
        return new Candidate(new LoanReference(loanNumber, "01"), ANCHOR, "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", scenario));
    }

    private EligibilityReport run(Candidate... candidates) {
        return new EligibilityRun(() -> Stream.of(candidates), planner).run();
    }

    @Test
    void plansEveryCommunicationOfEveryCandidate() {
        var report = run(candidate("1001", "REPRESENTATION"), candidate("1002", "REPRESENTATION"));

        assertEquals(List.of("1001", "1001", "1002", "1002"),
                report.planned().stream().map(e -> e.loan().loanNumber()).toList());
        assertTrue(report.withoutStrategy().isEmpty());
    }

    @Test
    void aCandidateWithNoStrategyIsReportedAndTheRunCarriesOn() {
        var unknown = candidate("1002", "NO_DD_MANDATE");

        var report = run(candidate("1001", "REPRESENTATION"), unknown, candidate("1003", "REPRESENTATION"));

        assertEquals(List.of(unknown), report.withoutStrategy());
        assertEquals(List.of("1001", "1001", "1003", "1003"),
                report.planned().stream().map(PlannedEntry::loan).map(LoanReference::loanNumber).toList());
    }

    @Test
    void anEmptySourcePlansNothing() {
        var report = run();

        assertTrue(report.planned().isEmpty());
        assertTrue(report.withoutStrategy().isEmpty());
    }

    @Test
    void theCandidateStreamIsClosedWhenTheRunEnds() {
        var closed = new AtomicBoolean(false);
        CandidateSource source = () -> Stream.of(candidate("1001", "REPRESENTATION")).onClose(() -> closed.set(true));

        new EligibilityRun(source, planner).run();

        assertTrue(closed.get());
    }
}
