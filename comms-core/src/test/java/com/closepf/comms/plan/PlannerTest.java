package com.closepf.comms.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.NoApplicableStrategyException;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PlannerTest {

    private static final LocalDate UNPAID_RECEIVED = LocalDate.of(2026, 12, 1);

    private static Strategy strategy(String name, String scenario, int firstDay, int secondDay) {
        return new Strategy(name,
                new Criteria(Map.of("context", "PL", "scenario", scenario)),
                new Sequence(List.of(
                        new Communication(name + "-1", Channel.LETTER, firstDay, "T1"),
                        new Communication(name + "-2", Channel.LETTER, secondDay, "T2"))));
    }

    private final Planner planner = new Planner(new StrategyBook(List.of(
            strategy("representation", "REPRESENTATION", 3, 10),
            strategy("technical-default", "TECHNICAL_DEFAULT", 5, 14))));

    private List<PlannedEntry> plan(Candidate candidate) {
        return planner.plan(candidate, planner.strategyFor(candidate));
    }

    private static Candidate candidate(LoanReference loan, String scenario) {
        return new Candidate(loan, UNPAID_RECEIVED, "UNPAIDS_JOB", Map.of("context", "PL", "scenario", scenario));
    }

    @Test
    void plansEveryCommunicationOfTheSelectedSequenceFromTheAnchorDate() {
        var entries = plan(candidate(new LoanReference("1001", "01"), "REPRESENTATION"));

        assertEquals(List.of(LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 11)),
                entries.stream().map(e -> e.scheduled().dueDate()).toList());
        assertEquals(List.of("representation-1", "representation-2"),
                entries.stream().map(e -> e.scheduled().communication().code()).toList());
    }

    @Test
    void eachScenarioGetsItsOwnSequence() {
        var entries = plan(candidate(new LoanReference("1002", "01"), "TECHNICAL_DEFAULT"));

        assertEquals(List.of(LocalDate.of(2026, 12, 6), LocalDate.of(2026, 12, 15)),
                entries.stream().map(e -> e.scheduled().dueDate()).toList());
    }

    @Test
    void everyEntryCarriesTheLoanAndTheStrategyName() {
        var loan = new LoanReference("1003", "02");

        var entries = plan(candidate(loan, "REPRESENTATION"));

        assertEquals(List.of(loan, loan), entries.stream().map(PlannedEntry::loan).toList());
        assertEquals(List.of("representation", "representation"), entries.stream().map(PlannedEntry::strategyName).toList());
    }

    @Test
    void aCandidateWithNoStrategyIsRefused() {
        assertThrows(NoApplicableStrategyException.class,
                () -> plan(candidate(new LoanReference("1004", "01"), "NO_DD_MANDATE")));
    }

    @Test
    void aLoanReferenceNeedsBothANumberAndASuffix() {
        assertThrows(IllegalArgumentException.class, () -> new LoanReference(" ", "01"));
        assertThrows(IllegalArgumentException.class, () -> new LoanReference("1001", null));
    }

    @Test
    void aCandidateNeedsALoanAnAnchorDateAnOriginAndAttributes() {
        var loan = new LoanReference("1005", "01");
        var attributes = Map.of("a", "b");

        assertThrows(IllegalArgumentException.class, () -> new Candidate(null, UNPAID_RECEIVED, "UNPAIDS_JOB", attributes));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, null, "UNPAIDS_JOB", attributes));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, UNPAID_RECEIVED, " ", attributes));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, UNPAID_RECEIVED, "UNPAIDS_JOB", null));
    }
}
