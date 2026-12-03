package com.closepf.comms.frontend.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LoanFormTest {

    private static final LoanEntry FIRST =
            new LoanEntry("1001", "01", "2026-11-25", "AUTOMATED_UNPAIDS", "PL", "REPRESENTATION", "DIGITAL", "");
    private static final LoanEntry SECOND =
            new LoanEntry("1002", "01", "2026-12-01", "MANUAL_UNPAIDS", "PL", "TECHNICAL_DEFAULT", "DIGITAL", "");

    @Test
    void addingALoanPutsABlankOneAtTheEnd() {
        assertEquals(new LoanForm(List.of(FIRST, SECOND, LoanEntry.blank())),
                new LoanForm(List.of(FIRST, SECOND)).withBlankLoan());
    }

    @Test
    void removingALoanKeepsTheOthersInOrder() {
        assertEquals(new LoanForm(List.of(SECOND)), new LoanForm(List.of(FIRST, SECOND)).without(0));
    }

    @Test
    void removingAPositionThatDoesNotExistChangesNothing() {
        var form = new LoanForm(List.of(FIRST, SECOND));

        assertEquals(form, form.without(2));
        assertEquals(form, form.without(-1));
    }

    @Test
    void problemsNameTheRowTheWayThePresenterSeesIt() {
        var form = new LoanForm(List.of(FIRST, new LoanEntry("1002", "01", "soon", "MANUAL_UNPAIDS", "PL", "", "DIGITAL", "")));

        assertEquals(List.of("Row 2: anchor date must be a date such as 2026-12-01", "Row 2: scenario is required"),
                form.problems());
    }

    @Test
    void aFormWithNoLoansCannotRun() {
        assertEquals(List.of("Add at least one loan."), new LoanForm(null).problems());
    }

    @Test
    void aCompleteFormBecomesCandidatesInOrder() {
        assertEquals(List.of(
                new Candidate(new LoanReference("1001", "01"), LocalDate.of(2026, 11, 25), "AUTOMATED_UNPAIDS",
                        Map.of("context", "PL", "scenario", "REPRESENTATION", "customer-type", "DIGITAL")),
                new Candidate(new LoanReference("1002", "01"), LocalDate.of(2026, 12, 1), "MANUAL_UNPAIDS",
                        Map.of("context", "PL", "scenario", "TECHNICAL_DEFAULT", "customer-type", "DIGITAL"))),
                new LoanForm(List.of(FIRST, SECOND)).candidates());
    }

    @Test
    void theFormStartsFromTheConfiguredSampleLoans() {
        var sample = new SampleLoan("1001", "01", LocalDate.of(2026, 11, 25), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", "REPRESENTATION", "customer-type", "DIGITAL"));

        assertEquals(new LoanForm(List.of(FIRST)), LoanForm.from(List.of(sample)));
    }
}
