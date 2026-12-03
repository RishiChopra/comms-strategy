package com.closepf.comms.eligibility.run;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.closepf.comms.eligibility.planstore.InMemoryPlanStore;
import com.closepf.comms.eligibility.planstore.PlanStore;
import com.closepf.comms.eligibility.planstore.PlanStore.SaveResult;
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
import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.ScheduledCommunication;
import com.closepf.comms.strategy.Strategy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Runs the real missed-payment pathways over loans like those in the business input sheet (non-digital customers). */
class EligibilityRunTest {

    private static final LocalDate START = LocalDate.of(2026, 12, 1);

    private static final Strategy REPRESENTATION = Pathways.NON_DIGITAL_REPRESENTATION;
    private static final Strategy TECHNICAL_DEFAULT = Pathways.NON_DIGITAL_TECHNICAL_DEFAULT;

    private final Planner planner = new Planner(Pathways.BOOK);

    private final InMemoryPlanStore store = new InMemoryPlanStore();

    private static LoanReference loan(String loanNumber) {
        return new LoanReference(loanNumber, "01");
    }

    private static Candidate candidate(String loanNumber, String scenario) {
        return candidate(loanNumber, START, scenario);
    }

    private static Candidate candidate(String loanNumber, LocalDate startDate, String scenario) {
        return new Candidate(loan(loanNumber), startDate, "AUTOMATED_UNPAIDS", Pathways.attributes(scenario, "NON_DIGITAL"));
    }

    private static final String ALREADY_PLANNED = "already planned for anchor date 2026-12-01";
    private static final String CONFLICT = "loan 5000012232/01 is already planned for anchor date 2026-12-01 under strategy 'MP_NON_DIGI_REP'"
            + " but now meets strategy 'MP_NON_DIGI_TECD'; a loan must meet one strategy";

    /** Every communication of the strategy, due its day after the start date, as the planner is to produce them. */
    private static List<PlannedEntry> entriesOf(Strategy strategy, String loanNumber, LocalDate startDate) {
        return strategy.sequence().communications().stream()
                .map(c -> new PlannedEntry(loan(loanNumber), startDate, "AUTOMATED_UNPAIDS", strategy.name(), new ScheduledCommunication(c, c.dueOn(startDate))))
                .toList();
    }

    /** The outcome expected for a non-digital representation candidate that passes everything. */
    private static PlannedCandidate planned(String loanNumber) {
        return new PlannedCandidate(candidate(loanNumber, "REPRESENTATION"), entriesOf(REPRESENTATION, loanNumber, START));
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
        var report = run(candidate("5000012232", "REPRESENTATION"), candidate("5000012233", "REPRESENTATION"));

        assertEquals(report(planned("5000012232"), planned("5000012233")), report);
    }

    @Test
    void aCandidateWithNoStrategyIsReportedAndTheRunCarriesOn() {
        var unknown = candidate("5000012233", "NO_DD_MANDATE");

        var report = run(candidate("5000012232", "REPRESENTATION"), unknown, candidate("5000012234", "REPRESENTATION"));

        assertEquals(report(planned("5000012232"), new NoStrategyCandidate(unknown), planned("5000012234")), report);
    }

    @Test
    void anEmptySourcePlansNothing() {
        assertEquals(report(), run());
    }

    @Test
    void theCandidateStreamIsClosedWhenTheRunEnds() {
        var closed = new AtomicBoolean(false);
        CandidateSource source = () -> Stream.of(candidate("5000012232", "REPRESENTATION")).onClose(() -> closed.set(true));

        new EligibilityRun(source, planner, List.of(), store).run();

        assertTrue(closed.get());
    }

    @Test
    void aCandidateThatARuleRefusesIsSkippedWithTheReasonAndNothingIsPlannedForIt() {
        var refused = candidate("5000012233", "REPRESENTATION");

        var report = run(List.of(skipLoan("5000012233", "payment arrangement in place")), candidate("5000012232", "REPRESENTATION"), refused);

        assertEquals(report(planned("5000012232"), new SkippedCandidate(refused, "payment arrangement in place")), report);
    }

    @Test
    void theFirstRuleToRefuseDecidesAndLaterRulesAreNotAsked() {
        var asked = new AtomicBoolean(false);
        EligibilityRule second = candidate -> {
            asked.set(true);
            return Optional.of("payment arrangement in place");
        };
        var refused = candidate("5000012232", "REPRESENTATION");

        var report = run(List.of(skipLoan("5000012232", "loan is paid off"), second), refused);

        assertEquals(report(new SkippedCandidate(refused, "loan is paid off")), report);
        assertFalse(asked.get());
    }

    @Test
    void aCandidateEveryRulePassesIsPlanned() {
        var report = run(List.of(skipLoan("9999", "never matches")), candidate("5000012232", "REPRESENTATION"));

        assertEquals(report(planned("5000012232")), report);
    }

    @Test
    void rulesAreNotAskedAboutACandidateWithNoStrategy() {
        var asked = new AtomicBoolean(false);
        EligibilityRule rule = candidate -> {
            asked.set(true);
            return Optional.of("refused");
        };
        var unknown = candidate("5000012232", "NO_DD_MANDATE");

        var report = run(List.of(rule), unknown);

        assertEquals(report(new NoStrategyCandidate(unknown)), report);
        assertFalse(asked.get());
    }

    @Test
    void plannedEntriesAreSaved() {
        var candidate = candidate("5000012232", "REPRESENTATION");

        run(candidate);

        assertEquals(entriesOf(REPRESENTATION, "5000012232", START), store.saved());
    }

    @Test
    void aSkippedOrUnknownCandidateIsNotSaved() {
        run(List.of(skipLoan("5000012232", "payment arrangement in place")), candidate("5000012232", "REPRESENTATION"), candidate("5000012233", "NO_DD_MANDATE"));

        assertEquals(List.of(), store.saved());
    }

    @Test
    void aLoanAlreadyPlannedForTheSameAnchorDateIsSkippedAndNotPlannedAgain() {
        var candidate = candidate("5000012232", "REPRESENTATION");
        run(candidate);

        var report = run(candidate);

        assertEquals(report(new SkippedCandidate(candidate, ALREADY_PLANNED)), report);
        assertEquals(entriesOf(REPRESENTATION, "5000012232", START), store.saved());
    }

    @Test
    void aNewAnchorDateForTheSameLoanIsPlanned() {
        run(candidate("5000012232", "REPRESENTATION"));
        var later = candidate("5000012232", START.plusDays(30), "REPRESENTATION");

        var report = run(later);

        var expected = entriesOf(REPRESENTATION, "5000012232", START.plusDays(30));
        assertEquals(report(new PlannedCandidate(later, expected)), report);
        assertEquals(entriesOf(REPRESENTATION, "5000012232", START).size() * 2, store.saved().size());
    }

    @Test
    void theSameLoanTwiceInOneRunIsPlannedOnce() {
        var candidate = candidate("5000012232", "REPRESENTATION");

        var report = run(candidate, candidate);

        assertEquals(report(planned("5000012232"), new SkippedCandidate(candidate, ALREADY_PLANNED)), report);
    }

    @Test
    void aLoanAlreadyPlannedIsSkippedBeforeAnyRuleIsAsked() {
        var candidate = candidate("5000012232", "REPRESENTATION");
        run(candidate);
        var asked = new AtomicBoolean(false);
        EligibilityRule rule = c -> {
            asked.set(true);
            return Optional.of("payment arrangement in place");
        };

        var report = run(List.of(rule), candidate);

        assertEquals(report(new SkippedCandidate(candidate, ALREADY_PLANNED)), report);
        assertFalse(asked.get());
    }

    @Test
    void aLoanThatMeetsAnotherStrategyForTheSameAnchorDateFailsAndIsNotPlannedAgain() {
        var representation = candidate("5000012232", "REPRESENTATION");
        var technicalDefault = candidate("5000012232", "TECHNICAL_DEFAULT");

        var report = run(representation, technicalDefault);

        assertEquals(report(new PlannedCandidate(representation, entriesOf(REPRESENTATION, "5000012232", START)),
                new FailedCandidate(technicalDefault, new IllegalStateException(CONFLICT))), report);
        assertEquals(entriesOf(REPRESENTATION, "5000012232", START), store.saved());
    }

    @Test
    void aLoanLosingTheRaceToASecondRunUnderTheSameStrategyIsSkipped() {
        var candidate = candidate("5000012232", "REPRESENTATION");

        var report = runWithStoreThatLosesTheRaceTo("MP_NON_DIGI_REP", candidate);

        assertEquals(report(new SkippedCandidate(candidate, ALREADY_PLANNED)), report);
    }

    @Test
    void aLoanLosingTheRaceToASecondRunUnderAnotherStrategyFails() {
        var candidate = candidate("5000012232", "TECHNICAL_DEFAULT");

        var report = runWithStoreThatLosesTheRaceTo("MP_NON_DIGI_REP", candidate);

        assertEquals(report(new FailedCandidate(candidate, new IllegalStateException(CONFLICT))), report);
    }

    /** A store whose look finds nothing but whose save finds that another run got there first, as in a real race. */
    private EligibilityReport runWithStoreThatLosesTheRaceTo(String otherRunsStrategy, Candidate candidate) {
        PlanStore racing = new PlanStore() {
            @Override
            public Optional<String> plannedStrategy(LoanReference loan, LocalDate anchorDate) {
                return Optional.empty();
            }

            @Override
            public SaveResult save(List<PlannedEntry> entries) {
                return new SaveResult.AlreadyPlanned(otherRunsStrategy);
            }
        };
        return new EligibilityRun(() -> Stream.of(candidate), planner, List.of(), racing).run();
    }

    @Test
    void aRuleThatThrowsFailsOnlyThatCandidateAndTheRunCarriesOn() {
        var failing = candidate("5000012233", "REPRESENTATION");
        EligibilityRule broken = candidate -> {
            if (candidate.loan().loanNumber().equals("5000012233")) {
                throw new IllegalStateException("boom");
            }
            return Optional.empty();
        };

        var report = run(List.of(broken), candidate("5000012232", "REPRESENTATION"), failing, candidate("5000012234", "REPRESENTATION"));

        assertEquals(report(planned("5000012232"), new FailedCandidate(failing, new IllegalStateException("boom")),
                planned("5000012234")), report);
        assertEquals(entriesOf(REPRESENTATION, "5000012232", START).size() + entriesOf(REPRESENTATION, "5000012234", START).size(), store.saved().size());
    }

    @Test
    void aCandidateWhoseSaveFailsIsReportedAsFailedAndNotAsPlanned() {
        var failing = candidate("5000012232", "REPRESENTATION");
        PlanStore brokenStore = new PlanStore() {
            @Override
            public Optional<String> plannedStrategy(LoanReference loan, LocalDate anchorDate) {
                return Optional.empty();
            }

            @Override
            public SaveResult save(List<PlannedEntry> entries) {
                throw new IllegalStateException("database down");
            }
        };

        var report = new EligibilityRun(() -> Stream.of(failing), planner, List.of(), brokenStore).run();

        assertEquals(report(new FailedCandidate(failing, new IllegalStateException("database down"))), report);
    }

    @Test
    void everyPathwayIsPlannedWithItsOwnSequence() {
        var digitalRepresentation = new Candidate(loan("5000012234"), START, "AUTOMATED_UNPAIDS", Pathways.attributes("REPRESENTATION", "DIGITAL"));
        var digitalTechnicalDefault = new Candidate(loan("5000012235"), START, "AUTOMATED_UNPAIDS", Pathways.attributes("TECHNICAL_DEFAULT", "DIGITAL"));
        var nonDigitalRepresentation = candidate("5000012232", "REPRESENTATION");
        var nonDigitalTechnicalDefault = candidate("5000012233", "TECHNICAL_DEFAULT");

        var report = run(digitalRepresentation, digitalTechnicalDefault, nonDigitalRepresentation, nonDigitalTechnicalDefault);

        assertEquals(report(
                new PlannedCandidate(digitalRepresentation, entriesOf(Pathways.DIGITAL_REPRESENTATION, "5000012234", START)),
                new PlannedCandidate(digitalTechnicalDefault, entriesOf(Pathways.DIGITAL_TECHNICAL_DEFAULT, "5000012235", START)),
                new PlannedCandidate(nonDigitalRepresentation, entriesOf(REPRESENTATION, "5000012232", START)),
                new PlannedCandidate(nonDigitalTechnicalDefault, entriesOf(TECHNICAL_DEFAULT, "5000012233", START))), report);
        assertEquals(12 + 12 + 11 + 10, report.plannedEntries().size());
    }

    @Test
    void rulesAreAskedInTheOrderGivenAndEachSeesTheCandidate() {
        var asked = new ArrayList<String>();
        EligibilityRule first = c -> {
            asked.add("loan is paid off:" + c.loan().loanNumber());
            return Optional.empty();
        };
        EligibilityRule second = c -> {
            asked.add("payment arrangement in place:" + c.loan().loanNumber());
            return Optional.empty();
        };

        run(List.of(first, second), candidate("5000012232", "REPRESENTATION"), candidate("5000012233", "REPRESENTATION"));

        assertEquals(List.of("loan is paid off:5000012232", "payment arrangement in place:5000012232",
                "loan is paid off:5000012233", "payment arrangement in place:5000012233"), asked);
    }

    @Test
    void aSourceThatFailsPartWayThrowsToTheCallerAndKeepsWhatWasAlreadyPlanned() {
        var failure = new IllegalStateException("database down");
        CandidateSource source = () -> Stream.concat(
                Stream.of(candidate("5000012232", "REPRESENTATION"), candidate("5000012233", "REPRESENTATION")),
                Stream.generate(() -> {
                    throw failure;
                }));

        var thrown = assertThrows(IllegalStateException.class, () -> new EligibilityRun(source, planner, List.of(), store).run());

        assertSame(failure, thrown);
        assertEquals(entriesOf(REPRESENTATION, "5000012232", START).size() * 2, store.saved().size());
    }

    @Test
    void aSourceThatFailsBeforeSupplyingAnythingThrowsToTheCaller() {
        var failure = new IllegalStateException("database down");
        CandidateSource source = () -> {
            throw failure;
        };

        assertSame(failure, assertThrows(IllegalStateException.class, () -> new EligibilityRun(source, planner, List.of(), store).run()));
    }

    @Test
    void theCandidateStreamIsClosedEvenWhenTheSourceFails() {
        var closed = new AtomicBoolean(false);
        CandidateSource source = () -> Stream.<Candidate>generate(() -> {
            throw new IllegalStateException("database down");
        }).onClose(() -> closed.set(true));

        assertThrows(IllegalStateException.class, () -> new EligibilityRun(source, planner, List.of(), store).run());

        assertTrue(closed.get());
    }

    @Test
    void aRunNeedsASourceAPlannerRulesAndAStore() {
        CandidateSource source = Stream::empty;

        assertThrows(IllegalArgumentException.class, () -> new EligibilityRun(null, planner, List.of(), store));
        assertThrows(IllegalArgumentException.class, () -> new EligibilityRun(source, null, List.of(), store));
        assertThrows(IllegalArgumentException.class, () -> new EligibilityRun(source, planner, null, store));
        assertThrows(IllegalArgumentException.class, () -> new EligibilityRun(source, planner, List.of(), null));
        assertThrows(IllegalArgumentException.class, () -> new EligibilityRun(source, planner, Arrays.asList((EligibilityRule) null), store));
    }
}
