package com.closepf.comms.eligibility.run;

import com.closepf.comms.eligibility.outcome.CandidateOutcome;
import com.closepf.comms.eligibility.outcome.FailedCandidate;
import com.closepf.comms.eligibility.outcome.NoStrategyCandidate;
import com.closepf.comms.eligibility.outcome.PlannedCandidate;
import com.closepf.comms.eligibility.outcome.SkippedCandidate;
import com.closepf.comms.plan.PlannedEntry;
import java.util.List;

/** What one run did: the outcome for every candidate, in the order the source supplied them. */
public record EligibilityReport(List<CandidateOutcome> outcomes) {

    public EligibilityReport {
        outcomes = List.copyOf(outcomes);
    }

    /** Every entry planned in this run. */
    public List<PlannedEntry> plannedEntries() {
        return only(PlannedCandidate.class).stream().flatMap(planned -> planned.entries().stream()).toList();
    }

    public List<SkippedCandidate> skipped() {
        return only(SkippedCandidate.class);
    }

    /** These raise the alert. */
    public List<NoStrategyCandidate> withoutStrategy() {
        return only(NoStrategyCandidate.class);
    }

    /** These raise the alert. */
    public List<FailedCandidate> failed() {
        return only(FailedCandidate.class);
    }

    private <T extends CandidateOutcome> List<T> only(Class<T> kind) {
        return outcomes.stream().filter(kind::isInstance).map(kind::cast).toList();
    }
}
