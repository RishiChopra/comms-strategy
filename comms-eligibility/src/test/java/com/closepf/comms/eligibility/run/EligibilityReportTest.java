package com.closepf.comms.eligibility.run;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.eligibility.outcome.FailedCandidate;
import com.closepf.comms.eligibility.outcome.NoStrategyCandidate;
import com.closepf.comms.eligibility.outcome.PlannedCandidate;
import com.closepf.comms.eligibility.outcome.SkippedCandidate;
import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.ScheduledCommunication;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EligibilityReportTest {

    private static Candidate candidate(String loanNumber) {
        return new Candidate(new LoanReference(loanNumber, "01"), LocalDate.of(2026, 12, 1), "AUTOMATED_UNPAIDS",
                Map.of("context", "PL", "scenario", "REPRESENTATION"));
    }

    private static PlannedEntry entry(String loanNumber, String code) {
        return new PlannedEntry(new LoanReference(loanNumber, "01"), "representation",
                new ScheduledCommunication(new Communication(code, Channel.POSTAL, 3, "T"), LocalDate.of(2026, 12, 4)));
    }

    private final PlannedCandidate first = new PlannedCandidate(candidate("1001"), List.of(entry("1001", "REP-1"), entry("1001", "REP-2")));
    private final SkippedCandidate skipped = new SkippedCandidate(candidate("1002"), "claim received");
    private final NoStrategyCandidate noStrategy = new NoStrategyCandidate(candidate("1003"));
    private final FailedCandidate failed = new FailedCandidate(candidate("1004"), new IllegalStateException("boom"));
    private final PlannedCandidate second = new PlannedCandidate(candidate("1005"), List.of(entry("1005", "REP-1")));

    private final EligibilityReport report = new EligibilityReport(List.of(first, skipped, noStrategy, failed, second));

    @Test
    void plannedEntriesAreEveryEntryOfEveryPlannedCandidateInOrder() {
        assertEquals(List.of(entry("1001", "REP-1"), entry("1001", "REP-2"), entry("1005", "REP-1")), report.plannedEntries());
    }

    @Test
    void eachOtherKindOfOutcomeCanBeListed() {
        assertEquals(List.of(skipped), report.skipped());
        assertEquals(List.of(noStrategy), report.withoutStrategy());
        assertEquals(List.of(failed), report.failed());
    }

    @Test
    void anEmptyReportHasNothingInAnyList() {
        var empty = new EligibilityReport(List.of());

        assertEquals(List.of(), empty.plannedEntries());
        assertEquals(List.of(), empty.skipped());
        assertEquals(List.of(), empty.withoutStrategy());
        assertEquals(List.of(), empty.failed());
    }
}
