package com.closepf.comms.eligibility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.ScheduledCommunication;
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

    private static final Communication REP_1 = new Communication("REP-1", Channel.LETTER, 3, "T1");
    private static final Communication REP_2 = new Communication("REP-2", Channel.LETTER, 10, "T2");

    private final Planner planner = new Planner(new StrategyBook(List.of(
            new Strategy("representation",
                    new Criteria(Map.of("context", "PL", "scenario", "REPRESENTATION")),
                    new Sequence(List.of(REP_1, REP_2))))));

    private final InMemoryEntryStore store = new InMemoryEntryStore();

    private static LoanReference loan(String loanNumber) {
        return new LoanReference(loanNumber, "01");
    }

    private static Candidate candidate(String loanNumber, String scenario) {
        return new Candidate(loan(loanNumber), ANCHOR, "AUTOMATED_UNPAIDS", Map.of("context", "PL", "scenario", scenario));
    }

    /** The two entries a representation candidate is planned with. */
    private static List<PlannedEntry> representationEntries(String loanNumber) {
        return List.of(
                new PlannedEntry(loan(loanNumber), "representation", new ScheduledCommunication(REP_1, LocalDate.of(2026, 12, 4))),
                new PlannedEntry(loan(loanNumber), "representation", new ScheduledCommunication(REP_2, LocalDate.of(2026, 12, 11))));
    }

    private static List<PlannedEntry> concat(List<PlannedEntry> first, List<PlannedEntry> second) {
        return Stream.concat(first.stream(), second.stream()).toList();
    }

    private static EligibilityReport report(List<PlannedEntry> planned, List<SkippedCandidate> skipped, List<Candidate> withoutStrategy) {
        return new EligibilityReport(planned, skipped, withoutStrategy, List.of());
    }

    private EligibilityReport run(Candidate... candidates) {
        return run(List.of(), candidates);
    }

    private EligibilityReport run(List<EligibilityRule> rules, Candidate... candidates) {
        return new EligibilityRun(() -> Stream.of(candidates), planner, rules, store).run();
    }

    private static EligibilityRule skipLoan(String loanNumber, String reason) {
        return candidate -> candidate.loan().loanNumber().equals(loanNumber) ? Optional.of(reason) : Optional.empty();
    }

    @Test
    void plansEveryCommunicationOfEveryCandidate() {
        var report = run(candidate("1001", "REPRESENTATION"), candidate("1002", "REPRESENTATION"));

        assertEquals(report(
                concat(representationEntries("1001"), representationEntries("1002")), List.of(), List.of()), report);
    }

    @Test
    void aCandidateWithNoStrategyIsReportedAndTheRunCarriesOn() {
        var unknown = candidate("1002", "NO_DD_MANDATE");

        var report = run(candidate("1001", "REPRESENTATION"), unknown, candidate("1003", "REPRESENTATION"));

        assertEquals(report(
                concat(representationEntries("1001"), representationEntries("1003")), List.of(), List.of(unknown)), report);
    }

    @Test
    void anEmptySourcePlansNothing() {
        assertEquals(report(List.of(), List.of(), List.of()), run());
    }

    @Test
    void theCandidateStreamIsClosedWhenTheRunEnds() {
        var closed = new AtomicBoolean(false);
        CandidateSource source = () -> Stream.of(candidate("1001", "REPRESENTATION")).onClose(() -> closed.set(true));

        new EligibilityRun(source, planner, List.of(), store).run();

        assertTrue(closed.get());
    }

    @Test
    void aCandidateThatARuleRefusesIsSkippedWithTheReasonAndNothingIsPlannedForIt() {
        var refused = candidate("1002", "REPRESENTATION");

        var report = run(List.of(skipLoan("1002", "claim received")), candidate("1001", "REPRESENTATION"), refused);

        assertEquals(report(
                representationEntries("1001"), List.of(new SkippedCandidate(refused, "claim received")), List.of()), report);
    }

    @Test
    void theFirstRuleToRefuseDecidesAndLaterRulesAreNotAsked() {
        var asked = new AtomicBoolean(false);
        EligibilityRule second = candidate -> {
            asked.set(true);
            return Optional.of("second reason");
        };
        var refused = candidate("1001", "REPRESENTATION");

        var report = run(List.of(skipLoan("1001", "first reason"), second), refused);

        assertEquals(report(List.of(), List.of(new SkippedCandidate(refused, "first reason")), List.of()), report);
        assertFalse(asked.get());
    }

    @Test
    void aCandidateEveryRulePassesIsPlanned() {
        var report = run(List.of(skipLoan("9999", "never matches")), candidate("1001", "REPRESENTATION"));

        assertEquals(report(representationEntries("1001"), List.of(), List.of()), report);
    }

    @Test
    void rulesAreNotAskedAboutACandidateWithNoStrategy() {
        var asked = new AtomicBoolean(false);
        EligibilityRule rule = candidate -> {
            asked.set(true);
            return Optional.of("refused");
        };
        var unknown = candidate("1001", "NO_DD_MANDATE");

        var report = run(List.of(rule), unknown);

        assertEquals(report(List.of(), List.of(), List.of(unknown)), report);
        assertFalse(asked.get());
    }

    @Test
    void plannedEntriesAreSavedWithTheCandidate() {
        var candidate = candidate("1001", "REPRESENTATION");

        run(candidate);

        assertEquals(List.of(new InMemoryEntryStore.Saved(candidate, representationEntries("1001"))), store.saved());
    }

    @Test
    void aSkippedOrUnknownCandidateIsNotSaved() {
        run(List.of(skipLoan("1001", "claim received")), candidate("1001", "REPRESENTATION"), candidate("1002", "NO_DD_MANDATE"));

        assertEquals(List.of(), store.saved());
    }

    @Test
    void aLoanAlreadyPlannedForTheSameAnchorDateIsSkippedAndNotPlannedAgain() {
        var candidate = candidate("1001", "REPRESENTATION");
        run(candidate);

        var report = run(candidate);

        assertEquals(report(List.of(),
                List.of(new SkippedCandidate(candidate, "already planned for anchor date 2026-12-01")), List.of()), report);
        assertEquals(1, store.saved().size());
    }

    @Test
    void aNewAnchorDateForTheSameLoanIsPlanned() {
        run(candidate("1001", "REPRESENTATION"));
        var later = new Candidate(loan("1001"), ANCHOR.plusDays(30), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", "REPRESENTATION"));

        var report = run(later);

        assertEquals(2, report.planned().size());
        assertEquals(List.of(), report.skipped());
        assertEquals(2, store.saved().size());
    }

    @Test
    void theSameLoanTwiceInOneRunIsPlannedOnce() {
        var candidate = candidate("1001", "REPRESENTATION");

        var report = run(candidate, candidate);

        assertEquals(report(representationEntries("1001"),
                List.of(new SkippedCandidate(candidate, "already planned for anchor date 2026-12-01")), List.of()), report);
    }

    @Test
    void aRuleRefusalIsReportedBeforeAlreadyPlanned() {
        var candidate = candidate("1001", "REPRESENTATION");
        run(candidate);

        var report = run(List.of(skipLoan("1001", "claim received")), candidate);

        assertEquals(List.of(new SkippedCandidate(candidate, "claim received")), report.skipped());
    }

    @Test
    void aRuleThatThrowsFailsOnlyThatCandidateAndTheRunCarriesOn() {
        var failing = candidate("1002", "REPRESENTATION");
        EligibilityRule broken = candidate -> {
            if (candidate.loan().loanNumber().equals("1002")) {
                throw new IllegalStateException("boom");
            }
            return Optional.empty();
        };

        var report = run(List.of(broken), candidate("1001", "REPRESENTATION"), failing, candidate("1003", "REPRESENTATION"));

        assertEquals(new EligibilityReport(concat(representationEntries("1001"), representationEntries("1003")), List.of(), List.of(),
                List.of(new FailedCandidate(failing, "java.lang.IllegalStateException: boom"))), report);
        assertEquals(2, store.saved().size());
    }

    @Test
    void aCandidateWhoseSaveFailsIsReportedAsFailedAndNotAsPlanned() {
        var failing = candidate("1001", "REPRESENTATION");
        EntryStore brokenStore = new EntryStore() {
            @Override
            public boolean alreadyPlanned(Candidate candidate) {
                return false;
            }

            @Override
            public void save(Candidate candidate, List<PlannedEntry> entries) {
                throw new IllegalStateException("database down");
            }
        };

        var report = new EligibilityRun(() -> Stream.of(failing), planner, List.of(), brokenStore).run();

        assertEquals(new EligibilityReport(List.of(), List.of(), List.of(),
                List.of(new FailedCandidate(failing, "java.lang.IllegalStateException: database down"))), report);
    }
}
