package com.closepf.comms.eligibility.outcome;

import com.closepf.comms.plan.Candidate;

/** A candidate for which no strategy applies. */
public record NoStrategyCandidate(Candidate candidate) implements CandidateOutcome {
}
