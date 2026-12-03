package com.closepf.comms.eligibility.run;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.eligibility.outcome.FailedCandidate;
import com.closepf.comms.eligibility.outcome.NoStrategyCandidate;
import com.closepf.comms.eligibility.outcome.PlannedCandidate;
import com.closepf.comms.eligibility.outcome.SkippedCandidate;
import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.ScheduledCommunication;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class EligibilityReportTest {

    private static final LocalDate START = LocalDate.of(2026, 12, 1);

    private static Candidate candidate(String loanNumber) {
        return new Candidate(new LoanReference(loanNumber, "01"), START, "AUTOMATED_UNPAIDS",
                Pathways.attributes("REPRESENTATION", "NON_DIGITAL"));
    }

    /** The entry for the communication at this position of the non-digital representation pathway. */
    private static PlannedEntry entry(String loanNumber, int position) {
        var communication = Pathways.NON_DIGITAL_REPRESENTATION.sequence().communications().get(position);
        return new PlannedEntry(new LoanReference(loanNumber, "01"), START, "AUTOMATED_UNPAIDS", Pathways.NON_DIGITAL_REPRESENTATION.name(),
                new ScheduledCommunication(communication, communication.dueOn(START)));
    }

    private final PlannedCandidate first = new PlannedCandidate(candidate("5000012232"), List.of(entry("5000012232", 0), entry("5000012232", 1)));
    private final SkippedCandidate skipped = new SkippedCandidate(candidate("5000012233"), "payment arrangement in place");
    private final NoStrategyCandidate noStrategy = new NoStrategyCandidate(candidate("5000012234"));
    private final FailedCandidate failed = new FailedCandidate(candidate("5000012235"), new IllegalStateException("database down"));
    private final PlannedCandidate second = new PlannedCandidate(candidate("5000012236"), List.of(entry("5000012236", 0)));

    private final EligibilityReport report = new EligibilityReport(List.of(first, skipped, noStrategy, failed, second));

    @Test
    void plannedEntriesAreEveryEntryOfEveryPlannedCandidateInOrder() {
        assertEquals(List.of(entry("5000012232", 0), entry("5000012232", 1), entry("5000012236", 0)), report.plannedEntries());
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
