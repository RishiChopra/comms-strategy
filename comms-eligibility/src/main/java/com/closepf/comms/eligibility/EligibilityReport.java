package com.closepf.comms.eligibility;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.PlannedEntry;
import java.util.List;

/**
 * What one run did: the entries it planned, the candidates it skipped and why, and the candidates for which
 * no strategy applies and those that failed unexpectedly (both raise the alert).
 */
public record EligibilityReport(List<PlannedEntry> planned, List<SkippedCandidate> skipped,
        List<Candidate> withoutStrategy, List<FailedCandidate> failed) {

    public EligibilityReport {
        planned = List.copyOf(planned);
        skipped = List.copyOf(skipped);
        withoutStrategy = List.copyOf(withoutStrategy);
        failed = List.copyOf(failed);
    }
}
