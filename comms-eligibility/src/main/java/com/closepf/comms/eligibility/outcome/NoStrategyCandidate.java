package com.closepf.comms.eligibility.outcome;

import com.closepf.comms.plan.Candidate;

/** A candidate for which no strategy applies. This raises the alert. */
public record NoStrategyCandidate(Candidate candidate) implements CandidateOutcome {
}
