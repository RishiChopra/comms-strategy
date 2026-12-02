package com.closepf.comms.eligibility.outcome;

import com.closepf.comms.plan.Candidate;

/** What happened to one candidate in a run. Consumers use a pattern-matching switch, so a new kind cannot be forgotten. */
public sealed interface CandidateOutcome
        permits PlannedCandidate, SkippedCandidate, NoStrategyCandidate, FailedCandidate {

    Candidate candidate();
}
