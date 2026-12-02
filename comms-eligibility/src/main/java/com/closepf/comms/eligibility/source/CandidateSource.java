package com.closepf.comms.eligibility.source;

import com.closepf.comms.plan.Candidate;
import java.util.stream.Stream;

/**
 * Supplied by each process (arrears, shortfall): finds the loans that may need communications and describes
 * each one as a {@link Candidate}. The caller closes the stream, so a database-backed source can release its cursor.
 */
public interface CandidateSource {

    Stream<Candidate> candidates();
}
