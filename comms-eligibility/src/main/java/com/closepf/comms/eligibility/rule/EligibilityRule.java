package com.closepf.comms.eligibility.rule;

import com.closepf.comms.plan.Candidate;
import java.util.Optional;

/**
 * One eligibility rule, supplied by a process. It either lets the candidate through (empty) or gives the reason
 * the candidate is skipped, such as "a claim has been received".
 */
@FunctionalInterface
public interface EligibilityRule {

    Optional<String> skipReason(Candidate candidate);
}
