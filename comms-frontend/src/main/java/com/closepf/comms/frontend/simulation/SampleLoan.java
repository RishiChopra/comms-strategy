package com.closepf.comms.frontend.simulation;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import java.time.LocalDate;
import java.util.Map;

/** An invented loan to try the strategies on, as written in the frontend's configuration. It never touches real data. */
public record SampleLoan(String loanNumber, String loanSuffix, LocalDate anchorDate, String origin, Map<String, String> attributes) {

    public SampleLoan {
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }

    public Candidate toCandidate() {
        return new Candidate(new LoanReference(loanNumber, loanSuffix), anchorDate, origin, attributes);
    }
}
