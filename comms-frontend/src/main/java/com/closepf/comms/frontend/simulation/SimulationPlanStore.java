package com.closepf.comms.frontend.simulation;

import com.closepf.comms.eligibility.planstore.PlanEntries;
import com.closepf.comms.eligibility.planstore.PlanStore;
import com.closepf.comms.eligibility.planstore.SaveResult;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Remembers what one simulation planned, so a loan entered twice is reported as already planned. Used by one run on one thread, then thrown away. */
final class SimulationPlanStore implements PlanStore {

    private final List<PlannedEntry> planned = new ArrayList<>();

    @Override
    public Optional<String> plannedStrategy(LoanReference loan, LocalDate anchorDate) {
        return planned.stream()
                .filter(e -> e.loan().equals(loan) && e.anchorDate().equals(anchorDate))
                .map(PlannedEntry::strategyName)
                .findFirst();
    }

    @Override
    public SaveResult save(List<PlannedEntry> entries) {
        PlanEntries.requireOnePlan(entries);
        Optional<String> existing = plannedStrategy(entries.getFirst().loan(), entries.getFirst().anchorDate());
        if (existing.isPresent()) {
            return new SaveResult.AlreadyPlanned(existing.get());
        }
        planned.addAll(entries);
        return new SaveResult.Saved();
    }
}
