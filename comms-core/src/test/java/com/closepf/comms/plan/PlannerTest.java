package com.closepf.comms.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.closepf.comms.strategy.NoApplicableStrategyException;
import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.ScheduledCommunication;
import com.closepf.comms.strategy.Strategy;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Plans the real missed-payment pathways for loans like the ones in the business input sheet. */
class PlannerTest {

    private final Planner planner = new Planner(Pathways.BOOK);

    private static Candidate candidate(String loanNumber, String loanSuffix, LocalDate startDate, String scenario, String customerType) {
        return new Candidate(new LoanReference(loanNumber, loanSuffix), startDate, "AUTOMATED_UNPAIDS",
                Pathways.attributes(scenario, customerType));
    }

    /** The entry the planner should produce for one communication of a strategy, found by its code. */
    private static PlannedEntry entry(Candidate candidate, Strategy strategy, String code, LocalDate dueDate) {
        var communication = strategy.sequence().communications().stream()
                .filter(c -> c.code().equals(code)).findFirst().orElseThrow();
        return new PlannedEntry(candidate.loan(), candidate.anchorDate(), candidate.origin(), strategy.name(), new ScheduledCommunication(communication, dueDate));
    }

    private List<PlannedEntry> plan(Candidate candidate) {
        return planner.plan(candidate, planner.findStrategy(candidate));
    }

    @Test
    void aNonDigitalLoanInRepresentationIsPlannedOnEveryStepOfItsPathway() {
        var loan = candidate("5000012232", "01", LocalDate.of(2026, 12, 1), "REPRESENTATION", "NON_DIGITAL");
        var strategy = Pathways.NON_DIGITAL_REPRESENTATION;

        assertEquals(List.of(
                entry(loan, strategy, "MP_NON_DIGI_REP_01", LocalDate.of(2026, 12, 1)),
                entry(loan, strategy, "MP_NON_DIGI_REP_02", LocalDate.of(2026, 12, 1)),
                entry(loan, strategy, "MP_NON_DIGI_REP_03", LocalDate.of(2026, 12, 7)),
                entry(loan, strategy, "MP_NON_DIGI_REP_04", LocalDate.of(2026, 12, 7)),
                entry(loan, strategy, "MP_NON_DIGI_REP_05", LocalDate.of(2026, 12, 9)),
                entry(loan, strategy, "MP_NON_DIGI_REP_06", LocalDate.of(2026, 12, 12)),
                entry(loan, strategy, "MP_NON_DIGI_REP_07", LocalDate.of(2026, 12, 15)),
                entry(loan, strategy, "MP_NON_DIGI_REP_08", LocalDate.of(2026, 12, 18)),
                entry(loan, strategy, "MP_NON_DIGI_REP_09", LocalDate.of(2026, 12, 22)),
                entry(loan, strategy, "MP_NON_DIGI_REP_10", LocalDate.of(2026, 12, 22)),
                entry(loan, strategy, "MP_NON_DIGI_REP_11", LocalDate.of(2026, 12, 25))), plan(loan));
    }

    @Test
    void aDigitalLoanInTechnicalDefaultGetsItsOwnEmailAndSmsSequence() {
        var loan = candidate("5000012234", "05", LocalDate.of(2026, 12, 2), "TECHNICAL_DEFAULT", "DIGITAL");
        var strategy = Pathways.DIGITAL_TECHNICAL_DEFAULT;

        assertEquals(List.of(
                entry(loan, strategy, "MP_DIGI_TECD_01", LocalDate.of(2026, 12, 2)),
                entry(loan, strategy, "MP_DIGI_TECD_02", LocalDate.of(2026, 12, 2)),
                entry(loan, strategy, "MP_DIGI_TECD_03", LocalDate.of(2026, 12, 7)),
                entry(loan, strategy, "MP_DIGI_TECD_04", LocalDate.of(2026, 12, 7)),
                entry(loan, strategy, "MP_DIGI_TECD_05", LocalDate.of(2026, 12, 9)),
                entry(loan, strategy, "MP_DIGI_TECD_06", LocalDate.of(2026, 12, 13)),
                entry(loan, strategy, "MP_DIGI_TECD_07", LocalDate.of(2026, 12, 16)),
                entry(loan, strategy, "MP_DIGI_TECD_08", LocalDate.of(2026, 12, 16)),
                entry(loan, strategy, "MP_DIGI_TECD_09", LocalDate.of(2026, 12, 19)),
                entry(loan, strategy, "MP_DIGI_TECD_10", LocalDate.of(2026, 12, 23)),
                entry(loan, strategy, "MP_DIGI_TECD_11", LocalDate.of(2026, 12, 23)),
                entry(loan, strategy, "MP_DIGI_TECD_12", LocalDate.of(2026, 12, 26))), plan(loan));
    }

    @Test
    void theDatesFollowTheStartDateOfTheLoanNotTheDayThePlannerRuns() {
        var early = candidate("5000012233", "03", LocalDate.of(2026, 12, 2), "REPRESENTATION", "DIGITAL");
        var late = candidate("5000012233", "03", LocalDate.of(2026, 12, 9), "REPRESENTATION", "DIGITAL");

        var firstEmail = Pathways.DIGITAL_REPRESENTATION.sequence().communications().get(0);
        assertEquals(new PlannedEntry(early.loan(), early.anchorDate(), "AUTOMATED_UNPAIDS", "MP_DIGI_REP", new ScheduledCommunication(firstEmail, LocalDate.of(2026, 12, 2))),
                plan(early).get(0));
        assertEquals(new PlannedEntry(late.loan(), late.anchorDate(), "AUTOMATED_UNPAIDS", "MP_DIGI_REP", new ScheduledCommunication(firstEmail, LocalDate.of(2026, 12, 9))),
                plan(late).get(0));
    }

    @Test
    void theStrategyIsFoundFromContextScenarioAndCustomerType() {
        assertEquals(Pathways.DIGITAL_REPRESENTATION,
                planner.findStrategy(candidate("5000012233", "03", LocalDate.of(2026, 12, 2), "REPRESENTATION", "DIGITAL")));
        assertEquals(Pathways.DIGITAL_TECHNICAL_DEFAULT,
                planner.findStrategy(candidate("5000012234", "05", LocalDate.of(2026, 12, 2), "TECHNICAL_DEFAULT", "DIGITAL")));
        assertEquals(Pathways.NON_DIGITAL_REPRESENTATION,
                planner.findStrategy(candidate("5000012232", "01", LocalDate.of(2026, 12, 1), "REPRESENTATION", "NON_DIGITAL")));
        assertEquals(Pathways.NON_DIGITAL_TECHNICAL_DEFAULT,
                planner.findStrategy(candidate("5000012241", "01", LocalDate.of(2026, 12, 10), "TECHNICAL_DEFAULT", "NON_DIGITAL")));
    }

    @Test
    void aLoanWithAScenarioNoPathwayCoversIsRefused() {
        assertThrows(NoApplicableStrategyException.class, () ->
                planner.findStrategy(candidate("5000012235", "01", LocalDate.of(2026, 12, 3), "NO_DD_MANDATE", "DIGITAL")));
    }

    @Test
    void aLoanWithoutACustomerTypeIsRefused() {
        var withoutCustomerType = new Candidate(new LoanReference("5000012236", "02"), LocalDate.of(2026, 12, 4),
                "AUTOMATED_UNPAIDS", Map.of("context", "PL", "scenario", "REPRESENTATION"));

        assertThrows(NoApplicableStrategyException.class, () -> planner.findStrategy(withoutCustomerType));
    }

    @Test
    void aLoanReferenceNeedsBothANumberAndASuffix() {
        assertThrows(IllegalArgumentException.class, () -> new LoanReference(" ", "01"));
        assertThrows(IllegalArgumentException.class, () -> new LoanReference("5000012232", null));
    }

    @Test
    void aCandidateNeedsALoanAStartDateAnOriginAndAttributes() {
        var loan = new LoanReference("5000012237", "01");
        var start = LocalDate.of(2026, 12, 5);
        var attributes = Pathways.attributes("REPRESENTATION", "NON_DIGITAL");

        assertThrows(IllegalArgumentException.class, () -> new Candidate(null, start, "AUTOMATED_UNPAIDS", attributes));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, null, "AUTOMATED_UNPAIDS", attributes));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, start, " ", attributes));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, start, "AUTOMATED_UNPAIDS", null));
    }

    @Test
    void aCandidateRefusesAnAttributeWithoutAKeyOrAValue() {
        var loan = new LoanReference("5000012237", "01");
        var start = LocalDate.of(2026, 12, 5);
        var withNullValue = new java.util.HashMap<String, String>();
        withNullValue.put("context", null);

        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, start, "AUTOMATED_UNPAIDS", Map.of("context", " ")));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, start, "AUTOMATED_UNPAIDS", Map.of(" ", "PL")));
        assertThrows(IllegalArgumentException.class, () -> new Candidate(loan, start, "AUTOMATED_UNPAIDS", withNullValue));
    }

    @Test
    void aPlannedEntryNeedsALoanAnAnchorDateAnOriginAStrategyNameAndAScheduledCommunication() {
        var loan = new LoanReference("5000012232", "01");
        var anchor = LocalDate.of(2026, 12, 1);
        var scheduled = new ScheduledCommunication(
                Pathways.NON_DIGITAL_REPRESENTATION.sequence().communications().getFirst(), LocalDate.of(2026, 12, 1));

        assertThrows(IllegalArgumentException.class, () -> new PlannedEntry(null, anchor, "AUTOMATED_UNPAIDS", "MP_NON_DIGI_REP", scheduled));
        assertThrows(IllegalArgumentException.class, () -> new PlannedEntry(loan, null, "AUTOMATED_UNPAIDS", "MP_NON_DIGI_REP", scheduled));
        assertThrows(IllegalArgumentException.class, () -> new PlannedEntry(loan, anchor, " ", "MP_NON_DIGI_REP", scheduled));
        assertThrows(IllegalArgumentException.class, () -> new PlannedEntry(loan, anchor, "AUTOMATED_UNPAIDS", " ", scheduled));
        assertThrows(IllegalArgumentException.class, () -> new PlannedEntry(loan, anchor, "AUTOMATED_UNPAIDS", "MP_NON_DIGI_REP", null));
    }

    @Test
    void aPlannerNeedsAStrategyBook() {
        assertThrows(IllegalArgumentException.class, () -> new Planner(null));
    }
}
