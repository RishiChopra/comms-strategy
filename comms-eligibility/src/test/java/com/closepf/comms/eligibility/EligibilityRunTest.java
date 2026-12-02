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
import java.util.Optional;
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
        return run(List.of(), candidates);
    }

    private EligibilityReport run(List<EligibilityRule> rules, Candidate... candidates) {
        return new EligibilityRun(() -> Stream.of(candidates), planner, rules).run();
    }

    private static EligibilityRule skipLoan(String loanNumber, String reason) {
        return candidate -> candidate.loan().loanNumber().equals(loanNumber) ? Optional.of(reason) : Optional.empty();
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

        new EligibilityRun(source, planner, List.of()).run();

        assertTrue(closed.get());
    }

    @Test
    void aCandidateThatARuleRefusesIsSkippedWithTheReasonAndNothingIsPlanned() {
        var refused = candidate("1002", "REPRESENTATION");

        var report = run(List.of(skipLoan("1002", "claim received")), candidate("1001", "REPRESENTATION"), refused);

        assertEquals(List.of(new SkippedCandidate(refused, "claim received")), report.skipped());
        assertEquals(List.of("1001", "1001"), report.planned().stream().map(e -> e.loan().loanNumber()).toList());
    }

    @Test
    void theFirstRuleToRefuseDecidesAndLaterRulesAreNotAsked() {
        var asked = new AtomicBoolean(false);
        EligibilityRule second = candidate -> {
            asked.set(true);
            return Optional.of("second reason");
        };

        var report = run(List.of(skipLoan("1001", "first reason"), second), candidate("1001", "REPRESENTATION"));

        assertEquals("first reason", report.skipped().get(0).reason());
        assertTrue(!asked.get());
    }

    @Test
    void aCandidateEveryRulePassesIsPlanned() {
        var report = run(List.of(skipLoan("9999", "never matches")), candidate("1001", "REPRESENTATION"));

        assertTrue(report.skipped().isEmpty());
        assertEquals(2, report.planned().size());
    }

    @Test
    void rulesAreNotAskedAboutACandidateWithNoStrategy() {
        var asked = new AtomicBoolean(false);
        EligibilityRule rule = candidate -> {
            asked.set(true);
            return Optional.of("refused");
        };

        var report = run(List.of(rule), candidate("1001", "NO_DD_MANDATE"));

        assertEquals(1, report.withoutStrategy().size());
        assertTrue(report.skipped().isEmpty());
        assertTrue(!asked.get());
    }
}
