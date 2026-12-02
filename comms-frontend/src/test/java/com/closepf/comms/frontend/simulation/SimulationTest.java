package com.closepf.comms.frontend.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SimulationTest {

    private static final LocalDate ANCHOR = LocalDate.of(2026, 12, 1);

    private static final StrategyBook BOOK = new StrategyBook(List.of(new Strategy("representation",
            new Criteria(Map.of("context", "PL", "scenario", "REPRESENTATION")),
            new Sequence(List.of(
                    new Communication("REP-1", Channel.LETTER, 3, "T1"),
                    new Communication("REP-2", Channel.LETTER, 10, "T2"))))));

    private final Simulation simulation = new Simulation(List.of(new PaidOffLoanRule()));

    private static Candidate candidate(String loanNumber, Map<String, String> attributes) {
        return new Candidate(new LoanReference(loanNumber, "01"), ANCHOR, "AUTOMATED_UNPAIDS", attributes);
    }

    private static Map<String, String> representation() {
        return Map.of("context", "PL", "scenario", "REPRESENTATION");
    }

    @Test
    void aPlannedLoanShowsItsStrategyAndEachCommunicationWithItsDueDate() {
        var result = simulation.run(BOOK, List.of(candidate("1001", representation())), LocalDate.of(2026, 12, 1));

        assertEquals(new SimulationResult(List.of(
                new ResultRow("1001/01", ANCHOR, "AUTOMATED_UNPAIDS", OutcomeKind.PLANNED, "representation", List.of(
                        new PlannedStep("REP-1", Channel.LETTER, LocalDate.of(2026, 12, 4), false),
                        new PlannedStep("REP-2", Channel.LETTER, LocalDate.of(2026, 12, 11), false))))), result);
    }

    @Test
    void aStepDueBeforeTodayIsOverdueButOneDueTodayIsNot() {
        var result = simulation.run(BOOK, List.of(candidate("1001", representation())), LocalDate.of(2026, 12, 11));

        assertEquals(List.of(
                new PlannedStep("REP-1", Channel.LETTER, LocalDate.of(2026, 12, 4), true),
                new PlannedStep("REP-2", Channel.LETTER, LocalDate.of(2026, 12, 11), false)),
                result.rows().getFirst().steps());
    }

    @Test
    void everyKindOfOutcomeBecomesOneRowInTheOrderOfTheLoans() {
        var planned = candidate("1001", representation());
        var paidOff = candidate("1002", Map.of("context", "PL", "scenario", "REPRESENTATION", "loan-status", "PAID_OFF"));
        var unknown = candidate("1003", Map.of("context", "PL", "scenario", "SOMETHING_NEW"));
        var again = candidate("1001", representation());

        var result = simulation.run(BOOK, List.of(planned, paidOff, unknown, again), LocalDate.of(2026, 12, 1));

        assertEquals(new SimulationResult(List.of(
                new ResultRow("1001/01", ANCHOR, "AUTOMATED_UNPAIDS", OutcomeKind.PLANNED, "representation", List.of(
                        new PlannedStep("REP-1", Channel.LETTER, LocalDate.of(2026, 12, 4), false),
                        new PlannedStep("REP-2", Channel.LETTER, LocalDate.of(2026, 12, 11), false))),
                new ResultRow("1002/01", ANCHOR, "AUTOMATED_UNPAIDS", OutcomeKind.SKIPPED, "loan is paid off", List.of()),
                new ResultRow("1003/01", ANCHOR, "AUTOMATED_UNPAIDS", OutcomeKind.NO_STRATEGY,
                        "no strategy matches {context=PL, scenario=SOMETHING_NEW}", List.of()),
                new ResultRow("1001/01", ANCHOR, "AUTOMATED_UNPAIDS", OutcomeKind.SKIPPED,
                        "already planned for anchor date 2026-12-01", List.of()))), result);
    }

    @Test
    void everyRunStartsWithAnEmptyStoreSoTheSameLoansArePlannedAgain() {
        var loans = List.of(candidate("1001", representation()));
        var today = LocalDate.of(2026, 12, 1);

        assertEquals(simulation.run(BOOK, loans, today), simulation.run(BOOK, loans, today));
    }

    @Test
    void itPlansWithTheStrategiesItIsGivenNotAFixedBook() {
        var slower = new StrategyBook(List.of(new Strategy("representation",
                new Criteria(Map.of("context", "PL", "scenario", "REPRESENTATION")),
                new Sequence(List.of(new Communication("REP-1", Channel.EMAIL, 7, "T9"))))));

        var result = simulation.run(slower, List.of(candidate("1001", representation())), LocalDate.of(2026, 12, 1));

        assertEquals(new SimulationResult(List.of(
                new ResultRow("1001/01", ANCHOR, "AUTOMATED_UNPAIDS", OutcomeKind.PLANNED, "representation", List.of(
                        new PlannedStep("REP-1", Channel.EMAIL, LocalDate.of(2026, 12, 8), false))))), result);
    }
}
