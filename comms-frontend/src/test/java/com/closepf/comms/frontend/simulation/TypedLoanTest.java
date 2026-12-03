package com.closepf.comms.frontend.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TypedLoanTest {

    private static final TypedLoan VALID =
            new TypedLoan("1001", "01", "2026-11-25", "AUTOMATED_UNPAIDS", "PL", "REPRESENTATION", "DIGITAL", "");

    @Test
    void aCompleteLoanHasNoProblemsAndBecomesACandidate() {
        assertEquals(List.of(), VALID.problems());
        assertEquals(new Candidate(new LoanReference("1001", "01"), LocalDate.of(2026, 11, 25), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", "REPRESENTATION", "customer-type", "DIGITAL")), VALID.toCandidate());
    }

    @Test
    void aLoanStatusThatWasFilledInBecomesAnAttribute() {
        var paidOff = new TypedLoan("1004", "01", "2026-11-20", "AUTOMATED_UNPAIDS", "PL", "REPRESENTATION", "DIGITAL", "PAID_OFF");

        assertEquals(Map.of("context", "PL", "scenario", "REPRESENTATION", "customer-type", "DIGITAL", "loan-status", "PAID_OFF"),
                paidOff.toCandidate().attributes());
    }

    @Test
    void aBlankLoanLacksEverything() {
        assertEquals(List.of("loan number is required", "loan suffix is required",
                "anchor date must be a date such as 2026-12-01", "origin is required",
                "context is required", "scenario is required", "customer type is required"), TypedLoan.blank().problems());
    }

    @Test
    void textThatIsNotADateIsAProblem() {
        var entry = new TypedLoan("1001", "01", "25/11/2026", "AUTOMATED_UNPAIDS", "PL", "REPRESENTATION", "DIGITAL", "");

        assertEquals(List.of("anchor date must be a date such as 2026-12-01"), entry.problems());
    }

    @Test
    void missingAndPaddedTextIsTrimmed() {
        assertEquals(VALID, new TypedLoan(" 1001 ", "01", " 2026-11-25", "AUTOMATED_UNPAIDS ", "PL", "REPRESENTATION", "DIGITAL", null));
    }

    @Test
    void aSampleLoanFromConfigurationBecomesTheSameEntry() {
        var sample = new SampleLoan("1001", "01", LocalDate.of(2026, 11, 25), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", "REPRESENTATION", "customer-type", "DIGITAL"));

        assertEquals(VALID, TypedLoan.from(sample));
    }
}
