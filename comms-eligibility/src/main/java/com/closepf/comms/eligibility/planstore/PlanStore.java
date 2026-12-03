package com.closepf.comms.eligibility.planstore;

import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Where plans are kept. A loan is planned once for each anchor date, under one strategy: the same loan and the same anchor
 * date are "already planned", so a run is safe to repeat.
 *
 * <p>Two runs can overlap (the job is scheduled several times a day), so looking and then saving is not safe on its own:
 * both could find nothing and both save. {@link #save} is therefore a single step that cannot be raced; the Oracle store
 * gets this from a unique key on the loan, the anchor date and the communication code.
 */
public interface PlanStore {

    /**
     * The strategy this loan is already planned under for this anchor date, if any. A cheap look that lets the run skip a
     * planned loan before the rules are asked; it can be out of date by the time of the save, so it is not the guard.
     */
    Optional<String> plannedStrategy(LoanReference loan, LocalDate anchorDate);

    /**
     * Saves the entries of one loan and anchor date as one indivisible step, unless that loan is already planned for that anchor
     * date, in which case nothing is saved.
     *
     * @throws IllegalArgumentException when there are no entries, or they are not all for one loan and one anchor date
     */
    SaveResult save(List<PlannedEntry> entries);

    /** What {@link #save} did. */
    sealed interface SaveResult {

        /** The entries were saved. */
        record Saved() implements SaveResult {}

        /** Nothing was saved: the loan is already planned for that anchor date under this strategy. */
        record AlreadyPlanned(String strategyName) implements SaveResult {}
    }

    /** The check every store makes before saving: at least one entry, all for the same loan and anchor date. */
    static void requireOneLoanAndAnchorDate(List<PlannedEntry> entries) {
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("There are no entries to save");
        }
        PlannedEntry first = entries.getFirst();
        if (entries.stream().anyMatch(e -> !e.loan().equals(first.loan()) || !e.anchorDate().equals(first.anchorDate()))) {
            throw new IllegalArgumentException("Entries to save must all be for one loan and one anchor date: " + first.loan());
        }
    }
}
