package com.closepf.comms.eligibility.outcome;

import com.closepf.comms.plan.Candidate;

/** A candidate that is not eligible, and why. */
public record SkippedCandidate(Candidate candidate, String reason) implements CandidateOutcome {
}
