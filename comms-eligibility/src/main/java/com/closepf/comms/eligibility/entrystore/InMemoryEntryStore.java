package com.closepf.comms.eligibility.entrystore;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Keeps the saved entries in memory, in order. For tests and for the frontend simulation; the real store is the Oracle entry table. */
public class InMemoryEntryStore implements EntryStore {

    public record Saved(Candidate candidate, List<PlannedEntry> entries) {}

    private final List<Saved> saved = new ArrayList<>();

    @Override
    public boolean alreadyPlanned(Candidate candidate) {
        LoanReference loan = candidate.loan();
        LocalDate anchorDate = candidate.anchorDate();
        return saved.stream().anyMatch(s -> s.candidate().loan().equals(loan) && s.candidate().anchorDate().equals(anchorDate));
    }

    @Override
    public void save(Candidate candidate, List<PlannedEntry> entries) {
        saved.add(new Saved(candidate, List.copyOf(entries)));
    }

    public List<Saved> saved() {
        return List.copyOf(saved);
    }
}
