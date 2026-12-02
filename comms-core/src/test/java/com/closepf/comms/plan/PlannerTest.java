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

    private static Candidate candidate(String loanId, String scenario, LocalDate anchor) {
        return new Candidate(loanId, Map.of("context", "PL", "scenario", scenario), anchor);
    }

    @Test
    void plansEveryCommunicationOfTheSelectedSequenceFromTheAnchor() {
        var entries = planner.plan(candidate("L1", "REPRESENTATION", LocalDate.of(2026, 12, 1)));

        assertEquals(List.of(LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 11)),
                entries.stream().map(e -> e.scheduled().dueDate()).toList());
        assertEquals(List.of("representation-1", "representation-2"),
                entries.stream().map(e -> e.scheduled().communication().code()).toList());
    }

    @Test
    void eachScenarioGetsItsOwnSequence() {
        var entries = planner.plan(candidate("L2", "TECHNICAL_DEFAULT", LocalDate.of(2026, 12, 1)));

        assertEquals(List.of(LocalDate.of(2026, 12, 6), LocalDate.of(2026, 12, 15)),
                entries.stream().map(e -> e.scheduled().dueDate()).toList());
    }

    @Test
    void everyEntryCarriesTheLoanAndTheStrategyName() {
        var entries = planner.plan(candidate("L3", "REPRESENTATION", LocalDate.of(2026, 12, 1)));

        assertEquals(List.of("L3", "L3"), entries.stream().map(PlannedEntry::loanId).toList());
        assertEquals(List.of("representation", "representation"), entries.stream().map(PlannedEntry::strategyName).toList());
    }

    @Test
    void aCandidateWithNoStrategyIsRefused() {
        assertThrows(NoApplicableStrategyException.class,
                () -> planner.plan(candidate("L4", "NO_DD_MANDATE", LocalDate.of(2026, 12, 1))));
    }

    @Test
    void aCandidateWithoutALoanIdOrAnchorIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Candidate(" ", Map.of("a", "b"), LocalDate.of(2026, 12, 1)));
        assertThrows(IllegalArgumentException.class, () -> new Candidate("L5", Map.of("a", "b"), null));
        assertThrows(IllegalArgumentException.class, () -> new Candidate("L5", null, LocalDate.of(2026, 12, 1)));
    }
}
