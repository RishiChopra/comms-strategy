package com.closepf.comms.eligibility;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.PlannedEntry;
import java.util.List;

/** What one run did: the entries it planned, and the candidates for which no strategy applies (these raise the alert). */
public record EligibilityReport(List<PlannedEntry> planned, List<Candidate> withoutStrategy) {

    public EligibilityReport {
        planned = List.copyOf(planned);
        withoutStrategy = List.copyOf(withoutStrategy);
    }
}
