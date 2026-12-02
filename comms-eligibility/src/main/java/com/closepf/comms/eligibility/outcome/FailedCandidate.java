package com.closepf.comms.eligibility.outcome;

import com.closepf.comms.plan.Candidate;

/** A candidate that could not be processed because something unexpected went wrong, and what it was. */
public record FailedCandidate(Candidate candidate, String error) implements CandidateOutcome {
}
