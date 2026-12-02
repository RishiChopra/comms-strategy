package com.closepf.comms.frontend.simulation;

import com.closepf.comms.eligibility.rule.EligibilityRule;
import com.closepf.comms.plan.Candidate;
import java.util.Optional;

/** Stand-in for the real arrears and shortfall rules, so the simulation can show a skipped loan: a loan marked paid off is refused. */
public class PaidOffLoanRule implements EligibilityRule {

    static final String STATUS_ATTRIBUTE = "loan-status";

    @Override
    public Optional<String> skipReason(Candidate candidate) {
        return "PAID_OFF".equals(candidate.attributes().get(STATUS_ATTRIBUTE))
                ? Optional.of("loan is paid off")
                : Optional.empty();
    }
}
