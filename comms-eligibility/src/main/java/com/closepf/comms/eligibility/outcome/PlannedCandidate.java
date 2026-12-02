package com.closepf.comms.eligibility.outcome;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.PlannedEntry;
import java.util.List;

/** A candidate that passed every check; its entries are planned and saved. */
public record PlannedCandidate(Candidate candidate, List<PlannedEntry> entries) implements CandidateOutcome {

    public PlannedCandidate {
        entries = List.copyOf(entries);
    }
}
