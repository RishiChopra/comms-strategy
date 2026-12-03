package com.closepf.comms.eligibility.planstore;

import com.closepf.comms.plan.PlannedEntry;
import java.util.List;

/** The one rule every {@link PlanStore} applies before saving: the entries are one plan, so one loan and one anchor date. */
public final class PlanEntries {

    private PlanEntries() {}

    /** @throws IllegalArgumentException when there are no entries, or they are not all for one loan and one anchor date */
    public static void requireOnePlan(List<PlannedEntry> entries) {
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("There are no entries to save");
        }
        PlannedEntry first = entries.getFirst();
        if (entries.stream().anyMatch(e -> !e.loan().equals(first.loan()) || !e.anchorDate().equals(first.anchorDate()))) {
            throw new IllegalArgumentException("Entries to save must all be for one loan and one anchor date: " + first.loan());
        }
    }
}
