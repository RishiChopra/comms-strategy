package com.closepf.comms.eligibility.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.closepf.comms.eligibility.entrystore.EntryStore;
import com.closepf.comms.eligibility.entrystore.InMemoryEntryStore;
import com.closepf.comms.eligibility.outcome.CandidateOutcome;
import com.closepf.comms.eligibility.outcome.FailedCandidate;
import com.closepf.comms.eligibility.outcome.NoStrategyCandidate;
import com.closepf.comms.eligibility.outcome.PlannedCandidate;
import com.closepf.comms.eligibility.outcome.SkippedCandidate;
import com.closepf.comms.eligibility.rule.EligibilityRule;
import com.closepf.comms.eligibility.source.CandidateSource;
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
                    new Sequence(List.of(REP_1, REP_2))),
            new Strategy("technical-default",
                    new Criteria(Map.of("context", "PL", "scenario", "TECHNICAL_DEFAULT")),
                    new Sequence(List.of(new Communication("TD-1", Channel.LETTER, 5, "T3")))))));

    private final InMemoryEntryStore store = new InMemoryEntryStore();

    private static LoanReference loan(String loanNumber) {
        return new LoanReference(loanNumber, "01");
    }

    private static Candidate candidate(String loanNumber, String scenario) {
        return new Candidate(loan(loanNumber), ANCHOR, "AUTOMATED_UNPAIDS", Map.of("context", "PL", "scenario", scenario));
    }

    private static final String ALREADY_PLANNED = "already planned for anchor date 2026-12-01";
    private static final String CONFLICT = "loan 1001/01 is already planned for anchor date 2026-12-01 under strategy 'representation'"
            + " but now meets strategy 'technical-default'; a loan must meet one strategy";

    /** The two entries a representation candidate is planned with. */
    private static List<PlannedEntry> representationEntries(String loanNumber) {
        return List.of(
                new PlannedEntry(loan(loanNumber), "representation", new ScheduledCommunication(REP_1, LocalDate.of(2026, 12, 4))),
                new PlannedEntry(loan(loanNumber), "representation", new ScheduledCommunication(REP_2, LocalDate.of(2026, 12, 11))));
    }

    /** The outcome expected for a representation candidate that passes everything. */
    private static PlannedCandidate planned(String loanNumber) {
        return new PlannedCandidate(candidate(loanNumber, "REPRESENTATION"), representationEntries(loanNumber));
    }

    private static EligibilityReport report(CandidateOutcome... outcomes) {
        return new EligibilityReport(List.of(outcomes));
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

        assertEquals(report(planned("1001"), planned("1002")), report);
    }

    @Test
    void aCandidateWithNoStrategyIsReportedAndTheRunCarriesOn() {
        var unknown = candidate("1002", "NO_DD_MANDATE");

        var report = run(candidate("1001", "REPRESENTATION"), unknown, candidate("1003", "REPRESENTATION"));

        assertEquals(report(planned("1001"), new NoStrategyCandidate(unknown), planned("1003")), report);
    }

    @Test
    void anEmptySourcePlansNothing() {
        assertEquals(report(), run());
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

        assertEquals(report(planned("1001"), new SkippedCandidate(refused, "claim received")), report);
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

        assertEquals(report(new SkippedCandidate(refused, "first reason")), report);
        assertFalse(asked.get());
    }

    @Test
    void aCandidateEveryRulePassesIsPlanned() {
        var report = run(List.of(skipLoan("9999", "never matches")), candidate("1001", "REPRESENTATION"));

        assertEquals(report(planned("1001")), report);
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

        assertEquals(report(new NoStrategyCandidate(unknown)), report);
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

        assertEquals(report(new SkippedCandidate(candidate, ALREADY_PLANNED)), report);
        assertEquals(1, store.saved().size());
    }

    @Test
    void aNewAnchorDateForTheSameLoanIsPlanned() {
        run(candidate("1001", "REPRESENTATION"));
        var later = new Candidate(loan("1001"), ANCHOR.plusDays(30), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", "REPRESENTATION"));

        var report = run(later);

        var expected = List.of(
                new PlannedEntry(loan("1001"), "representation", new ScheduledCommunication(REP_1, LocalDate.of(2027, 1, 3))),
                new PlannedEntry(loan("1001"), "representation", new ScheduledCommunication(REP_2, LocalDate.of(2027, 1, 10))));
        assertEquals(report(new PlannedCandidate(later, expected)), report);
        assertEquals(2, store.saved().size());
    }

    @Test
    void theSameLoanTwiceInOneRunIsPlannedOnce() {
        var candidate = candidate("1001", "REPRESENTATION");

        var report = run(candidate, candidate);

        assertEquals(report(planned("1001"), new SkippedCandidate(candidate, ALREADY_PLANNED)), report);
    }

    @Test
    void aLoanAlreadyPlannedIsSkippedBeforeAnyRuleIsAsked() {
        var candidate = candidate("1001", "REPRESENTATION");
        run(candidate);
        var asked = new AtomicBoolean(false);
        EligibilityRule rule = c -> {
            asked.set(true);
            return Optional.of("claim received");
        };

        var report = run(List.of(rule), candidate);

        assertEquals(report(new SkippedCandidate(candidate, ALREADY_PLANNED)), report);
        assertFalse(asked.get());
    }

    @Test
    void aLoanThatMeetsAnotherStrategyForTheSameAnchorDateFailsAndIsNotPlannedAgain() {
        var representation = candidate("1001", "REPRESENTATION");
        var technicalDefault = candidate("1001", "TECHNICAL_DEFAULT");

        var report = run(representation, technicalDefault);

        assertEquals(report(new PlannedCandidate(representation, representationEntries("1001")),
                new FailedCandidate(technicalDefault, new IllegalStateException(CONFLICT))), report);
        assertEquals(1, store.saved().size());
    }

    @Test
    void aLoanLosingTheRaceToASecondRunUnderTheSameStrategyIsSkipped() {
        var candidate = candidate("1001", "REPRESENTATION");

        var report = runWithStoreThatLosesTheRaceTo("representation", candidate);

        assertEquals(report(new SkippedCandidate(candidate, ALREADY_PLANNED)), report);
    }

    @Test
    void aLoanLosingTheRaceToASecondRunUnderAnotherStrategyFails() {
        var candidate = candidate("1001", "TECHNICAL_DEFAULT");

        var report = runWithStoreThatLosesTheRaceTo("representation", candidate);

        assertEquals(report(new FailedCandidate(candidate, new IllegalStateException(CONFLICT))), report);
    }

    /** A store whose look finds nothing but whose save finds that another run got there first, as in a real race. */
    private EligibilityReport runWithStoreThatLosesTheRaceTo(String otherRunsStrategy, Candidate candidate) {
        EntryStore racing = new EntryStore() {
            @Override
            public Optional<String> plannedStrategy(Candidate c) {
                return Optional.empty();
            }

            @Override
            public Optional<String> saveUnlessPlanned(Candidate c, List<PlannedEntry> entries) {
                return Optional.of(otherRunsStrategy);
            }
        };
        return new EligibilityRun(() -> Stream.of(candidate), planner, List.of(), racing).run();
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

        assertEquals(report(planned("1001"), new FailedCandidate(failing, new IllegalStateException("boom")),
                planned("1003")), report);
        assertEquals(2, store.saved().size());
    }

    @Test
    void aCandidateWhoseSaveFailsIsReportedAsFailedAndNotAsPlanned() {
        var failing = candidate("1001", "REPRESENTATION");
        EntryStore brokenStore = new EntryStore() {
            @Override
            public Optional<String> plannedStrategy(Candidate candidate) {
                return Optional.empty();
            }

            @Override
            public Optional<String> saveUnlessPlanned(Candidate candidate, List<PlannedEntry> entries) {
                throw new IllegalStateException("database down");
            }
        };

        var report = new EligibilityRun(() -> Stream.of(failing), planner, List.of(), brokenStore).run();

        assertEquals(report(new FailedCandidate(failing, new IllegalStateException("database down"))), report);
    }
}
