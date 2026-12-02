package com.closepf.comms.frontend.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LoanEntryTest {

    private static final LoanEntry VALID =
            new LoanEntry("1001", "01", "2026-11-25", "AUTOMATED_UNPAIDS", "PL", "REPRESENTATION", "");

    @Test
    void aCompleteLoanHasNoProblemsAndBecomesACandidate() {
        assertEquals(List.of(), VALID.problems());
        assertEquals(new Candidate(new LoanReference("1001", "01"), LocalDate.of(2026, 11, 25), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", "REPRESENTATION")), VALID.toCandidate());
    }

    @Test
    void aLoanStatusThatWasFilledInBecomesAnAttribute() {
        var paidOff = new LoanEntry("1004", "01", "2026-11-20", "AUTOMATED_UNPAIDS", "PL", "REPRESENTATION", "PAID_OFF");

        assertEquals(Map.of("context", "PL", "scenario", "REPRESENTATION", "loan-status", "PAID_OFF"),
                paidOff.toCandidate().attributes());
    }

    @Test
    void aBlankLoanLacksEverything() {
        assertEquals(List.of("loan number is required", "loan suffix is required",
                "anchor date must be a date such as 2026-12-01", "origin is required",
                "context is required", "scenario is required"), LoanEntry.blank().problems());
    }

    @Test
    void textThatIsNotADateIsAProblem() {
        var entry = new LoanEntry("1001", "01", "25/11/2026", "AUTOMATED_UNPAIDS", "PL", "REPRESENTATION", "");

        assertEquals(List.of("anchor date must be a date such as 2026-12-01"), entry.problems());
    }

    @Test
    void missingAndPaddedTextIsTrimmed() {
        assertEquals(VALID, new LoanEntry(" 1001 ", "01", " 2026-11-25", "AUTOMATED_UNPAIDS ", "PL", "REPRESENTATION", null));
    }

    @Test
    void aSampleLoanFromConfigurationBecomesTheSameEntry() {
        var sample = new SampleLoan("1001", "01", LocalDate.of(2026, 11, 25), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", "REPRESENTATION"));

        assertEquals(VALID, LoanEntry.from(sample));
    }
}
