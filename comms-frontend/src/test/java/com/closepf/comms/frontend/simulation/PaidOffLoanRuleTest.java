package com.closepf.comms.frontend.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PaidOffLoanRuleTest {

    private final PaidOffLoanRule rule = new PaidOffLoanRule();

    private static Candidate candidate(Map<String, String> attributes) {
        return new Candidate(new LoanReference("1001", "01"), LocalDate.of(2026, 12, 1), "AUTOMATED_UNPAIDS", attributes);
    }

    @Test
    void aPaidOffLoanIsRefused() {
        assertEquals(Optional.of("loan is paid off"), rule.skipReason(candidate(Map.of("loan-status", "PAID_OFF"))));
    }

    @Test
    void anyOtherLoanPasses() {
        assertEquals(Optional.empty(), rule.skipReason(candidate(Map.of("loan-status", "ACTIVE"))));
        assertEquals(Optional.empty(), rule.skipReason(candidate(Map.of())));
    }
}
