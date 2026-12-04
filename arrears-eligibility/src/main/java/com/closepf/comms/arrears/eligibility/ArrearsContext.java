package com.closepf.comms.arrears.eligibility;

import com.closepf.comms.eligibility.rule.EligibilityRule;
import com.closepf.comms.eligibility.source.CandidateSource;
import java.util.List;

/** What one context (PL, CL) brings to the job: where its candidates come from and the rules they must pass. */
public record ArrearsContext(String name, CandidateSource source, List<EligibilityRule> rules) {
}
