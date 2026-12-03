package com.closepf.comms.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.NoApplicableStrategyException;
import com.closepf.comms.strategy.ScheduledCommunication;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PlannerTest {

    private static final LocalDate UNPAID_RECEIVED = LocalDate.of(2026, 12, 1);

    private static final Communication REP_1 = new Communication("REP-1", Channel.POSTAL, 3, "T_REP_1");
    private static final Communication REP_2 = new Communication("REP-2", Channel.POSTAL, 10, "T_REP_2");
    private static final Communication TD_1 = new Communication("TD-1", Channel.POSTAL, 5, "T_TD_1");
    private static final Communication TD_2 = new Communication("TD-2", Channel.POSTAL, 14, "T_TD_2");

    private static final Strategy REPRESENTATION = new Strategy("representation",
            new Criteria(Map.of("context", "PL", "scenario", "REPRESENTATION")), new Sequence(List.of(REP_1, REP_2)));
    private static final Strategy TECHNICAL_DEFAULT = new Strategy("technical-default",
            new Criteria(Map.of("context", "PL", "scenario", "TECHNICAL_DEFAULT")), new Sequence(List.of(TD_1, TD_2)));

    private final Planner planner = new Planner(new StrategyBook(List.of(REPRESENTATION, TECHNICAL_DEFAULT)));

    private static Candidate candidate(LoanReference loan, String scenario) {
        return new Candidate(loan, UNPAID_RECEIVED, "AUTOMATED_UNPAIDS", Map.of("context", "PL", "scenario", scenario));
    }

    private static PlannedEntry entry(LoanReference loan, Strategy strategy, Communication communication, LocalDate dueDate) {
        return new PlannedEntry(loan, strategy.name(), new ScheduledCommunication(communication, dueDate));
    }

    private List<PlannedEntry> plan(Candidate candidate) {
        return planner.plan(candidate, planner.findStrategy(candidate));
    }

    @Test
    void plansEveryCommunicationOfTheSelectedSequenceFromTheAnchorDate() {
        var loan = new LoanReference("1001", "01");

        assertEquals(List.of(
                entry(loan, REPRESENTATION, REP_1, LocalDate.of(2026, 12, 4)),
                entry(loan, REPRESENTATION, REP_2, LocalDate.of(2026, 12, 11))),
                plan(candidate(loan, "REPRESENTATION")));
    }

    @Test
    void eachScenarioGetsItsOwnStrategyAndSequence() {
        var loan = new LoanReference("1002", "02");

        assertEquals(List.of(
                entry(loan, TECHNICAL_DEFAULT, TD_1, LocalDate.of(2026, 12, 6)),
                entry(loan, TECHNICAL_DEFAULT, TD_2, LocalDate.of(2026, 12, 15))),
                plan(candidate(loan, "TECHNICAL_DEFAULT")));
    }

    @Test
    void theStrategyIsFoundFromTheCandidatesAttributes() {
        assertEquals(REPRESENTATION, planner.findStrategy(candidate(new LoanReference("1003", "01"), "REPRESENTATION")));
        assertEquals(TECHNICAL_DEFAULT, planner.findStrategy(candidate(new LoanReference("1003", "01"), "TECHNICAL_DEFAULT")));
    }

    @Test
    void aCandidateWithNoStrategyIsRefused() {
        assertThrows(NoApplicableStrategyException.class,
                () -> planner.findStrategy(candidate(new LoanReference("1004", "01"), "NO_DD_MANDATE")));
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

        assertThrows(IllegalArgumentException.class, () -> new Candidate(null, UNPAID_RECEIVED, "AUTOMATED_UNPAIDS", attributes));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, null, "AUTOMATED_UNPAIDS", attributes));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, UNPAID_RECEIVED, " ", attributes));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, UNPAID_RECEIVED, "AUTOMATED_UNPAIDS", null));
    }
}
