package com.closepf.comms.eligibility.entrystore;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.PlannedEntry;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Keeps the saved entries in memory, in order. For tests and for the frontend simulation; the real store is the Oracle entry
 * table. Every method is synchronized, so looking and saving in {@link #saveUnlessPlanned} cannot be raced by another thread.
 */
public class InMemoryEntryStore implements EntryStore {

    public record Saved(Candidate candidate, List<PlannedEntry> entries) {}

    private final List<Saved> saved = new ArrayList<>();

    @Override
    public synchronized Optional<String> plannedStrategy(Candidate candidate) {
        return saved.stream()
                .filter(s -> s.candidate().loan().equals(candidate.loan()) && s.candidate().anchorDate().equals(candidate.anchorDate()))
                .map(s -> s.entries().getFirst().strategyName())
                .findFirst();
    }

    @Override
    public synchronized Optional<String> saveUnlessPlanned(Candidate candidate, List<PlannedEntry> entries) {
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("Nothing to save for " + candidate.loan());
        }
        Optional<String> existing = plannedStrategy(candidate);
        if (existing.isEmpty()) {
            saved.add(new Saved(candidate, List.copyOf(entries)));
        }
        return existing;
    }

    public synchronized List<Saved> saved() {
        return List.copyOf(saved);
    }
}
