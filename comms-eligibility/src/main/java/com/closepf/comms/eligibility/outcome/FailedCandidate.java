package com.closepf.comms.eligibility.outcome;

import com.closepf.comms.plan.Candidate;
import java.util.Objects;

/**
 * A candidate that could not be processed because something unexpected went wrong. {@code error} is the short text for
 * reports and the page; {@code cause} keeps the whole exception, with its stack trace, for whoever logs the failure.
 * Two failures are equal when they are for the same candidate with the same error text (an exception is only ever the
 * same object as itself, so it is left out of the comparison).
 */
public record FailedCandidate(Candidate candidate, String error, Throwable cause) implements CandidateOutcome {

    public FailedCandidate(Candidate candidate, Throwable cause) {
        this(candidate, cause.toString(), cause);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FailedCandidate failed && candidate.equals(failed.candidate) && error.equals(failed.error);
    }

    @Override
    public int hashCode() {
        return Objects.hash(candidate, error);
    }
}
