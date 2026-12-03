package com.closepf.comms.plan;

import java.time.LocalDate;
import java.util.Map;

/**
 * A loan that may need communications. The process (arrears, shortfall) supplies:
 * <ul>
 *   <li>{@code anchorDate}: the date the sequence counts from (arrears: unpd_received_date, shortfall: loan_cancelled_date);</li>
 *   <li>{@code origin}: how the loan got here (arrears: unpaids job or manual unpaid; shortfall: reverse unpaids
 *       automated cancellation or manual cancellation);</li>
 *   <li>{@code attributes}: what strategy selection looks at, such as {@code context=PL, scenario=REPRESENTATION, customer-type=DIGITAL}.</li>
 * </ul>
 */
public record Candidate(LoanReference loan, LocalDate anchorDate, String origin, Map<String, String> attributes) {

    public Candidate {
        if (loan == null || anchorDate == null || attributes == null) {
            throw new IllegalArgumentException("A candidate needs a loan, an anchor date and attributes");
        }
        if (origin == null || origin.isBlank()) {
            throw new IllegalArgumentException("Candidate " + loan + " needs an origin");
        }
        attributes.forEach((key, value) -> {
            if (key == null || key.isBlank() || value == null || value.isBlank()) {
                throw new IllegalArgumentException("Candidate " + loan + " has an attribute without a key or a value: " + key + "=" + value);
            }
        });
        attributes = Map.copyOf(attributes);
    }
}
