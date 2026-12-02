package com.closepf.comms.plan;

import java.time.LocalDate;
import java.util.Map;

/**
 * A loan that may need communications. The process (arrears, shortfall) decides the attributes, such as
 * {@code context=PL, scenario=REPRESENTATION}, and the anchor date the sequence counts from.
 */
public record Candidate(String loanId, Map<String, String> attributes, LocalDate anchor) {

    public Candidate {
        if (loanId == null || loanId.isBlank()) {
            throw new IllegalArgumentException("A candidate needs a loan id");
        }
        if (attributes == null || anchor == null) {
            throw new IllegalArgumentException("Candidate " + loanId + " needs attributes and an anchor date");
        }
        attributes = Map.copyOf(attributes);
    }
}
