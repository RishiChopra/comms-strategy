package com.closepf.comms.eligibility.planstore;

import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Keeps the saved entries in memory, in the order saved. For tests and for the frontend simulation; the real store is the
 * Oracle entry table. Every method is synchronized, so looking and saving in {@link #save} cannot be raced by another thread.
 */
public class InMemoryPlanStore implements PlanStore {

    private final List<PlannedEntry> saved = new ArrayList<>();

    @Override
    public synchronized Optional<String> plannedStrategy(LoanReference loan, LocalDate anchorDate) {
        return saved.stream()
                .filter(e -> e.loan().equals(loan) && e.anchorDate().equals(anchorDate))
                .map(PlannedEntry::strategyName)
                .findFirst();
    }

    @Override
    public synchronized SaveResult save(List<PlannedEntry> entries) {
        PlanStore.requireOneLoanAndAnchorDate(entries);
        Optional<String> existing = plannedStrategy(entries.getFirst().loan(), entries.getFirst().anchorDate());
        if (existing.isPresent()) {
            return new SaveResult.AlreadyPlanned(existing.get());
        }
        saved.addAll(entries);
        return new SaveResult.Saved();
    }

    public synchronized List<PlannedEntry> saved() {
        return List.copyOf(saved);
    }
}
