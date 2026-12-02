package com.closepf.comms.frontend.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SampleLoanTest {

    @Test
    void aSampleLoanBecomesTheCandidateTheEligibilityRunExpects() {
        var loan = new SampleLoan("1001", "01", LocalDate.of(2026, 11, 25), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", "REPRESENTATION"));

        assertEquals(new Candidate(new LoanReference("1001", "01"), LocalDate.of(2026, 11, 25), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", "REPRESENTATION")), loan.toCandidate());
    }

    @Test
    void aSampleLoanWithoutAttributesHasNoAttributes() {
        assertEquals(Map.of(), new SampleLoan("1001", "01", LocalDate.of(2026, 11, 25), "AUTOMATED_UNPAIDS", null).attributes());
    }
}
