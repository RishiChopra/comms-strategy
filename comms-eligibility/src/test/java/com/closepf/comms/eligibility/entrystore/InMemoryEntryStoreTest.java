package com.closepf.comms.eligibility.entrystore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.ScheduledCommunication;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class InMemoryEntryStoreTest {

    private static final LocalDate ANCHOR = LocalDate.of(2026, 12, 1);
    private static final LoanReference LOAN = new LoanReference("1001", "01");

    private final InMemoryEntryStore store = new InMemoryEntryStore();

    private static Candidate candidate(LocalDate anchor) {
        return new Candidate(LOAN, anchor, "AUTOMATED_UNPAIDS", Map.of("context", "PL", "scenario", "REPRESENTATION"));
    }

    private static List<PlannedEntry> entries(String strategy, LocalDate anchor) {
        return List.of(new PlannedEntry(LOAN, strategy, new ScheduledCommunication(
                new Communication("REP-1", Channel.POSTAL, 3, "T1"), anchor.plusDays(3))));
    }

    @Test
    void nothingIsPlannedUntilSomethingIsSaved() {
        assertEquals(Optional.empty(), store.plannedStrategy(candidate(ANCHOR)));
        assertEquals(List.of(), store.saved());
    }

    @Test
    void savingAnUnplannedLoanKeepsTheEntriesAndSaysWhichStrategyItIsPlannedUnder() {
        var candidate = candidate(ANCHOR);

        assertEquals(Optional.empty(), store.saveUnlessPlanned(candidate, entries("representation", ANCHOR)));

        assertEquals(Optional.of("representation"), store.plannedStrategy(candidate));
        assertEquals(List.of(new InMemoryEntryStore.Saved(candidate, entries("representation", ANCHOR))), store.saved());
    }

    @Test
    void savingAgainForTheSameLoanAndAnchorDateSavesNothingAndNamesTheStrategyAlreadyThere() {
        var candidate = candidate(ANCHOR);
        store.saveUnlessPlanned(candidate, entries("representation", ANCHOR));

        var result = store.saveUnlessPlanned(candidate, entries("technical-default", ANCHOR));

        assertEquals(Optional.of("representation"), result);
        assertEquals(List.of(new InMemoryEntryStore.Saved(candidate, entries("representation", ANCHOR))), store.saved());
    }

    @Test
    void aDifferentAnchorDateForTheSameLoanIsSaved() {
        var first = candidate(ANCHOR);
        var later = candidate(ANCHOR.plusDays(30));
        store.saveUnlessPlanned(first, entries("representation", ANCHOR));

        assertEquals(Optional.empty(), store.saveUnlessPlanned(later, entries("representation", ANCHOR.plusDays(30))));

        assertEquals(List.of(new InMemoryEntryStore.Saved(first, entries("representation", ANCHOR)),
                new InMemoryEntryStore.Saved(later, entries("representation", ANCHOR.plusDays(30)))), store.saved());
    }

    /** Many threads (as overlapping runs would be) all try to plan the same loan: exactly one may win. */
    @Test
    void whenManyRunsRaceToSaveTheSameLoanExactlyOneWins() throws Exception {
        int runs = 32;
        var candidate = candidate(ANCHOR);
        var start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(runs);
        List<Future<Optional<String>>> results = new ArrayList<>();
        for (int i = 0; i < runs; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return store.saveUnlessPlanned(candidate, entries("representation", ANCHOR));
            }));
        }
        start.countDown();
        List<Optional<String>> outcomes = new ArrayList<>();
        for (Future<Optional<String>> result : results) {
            outcomes.add(result.get());
        }
        pool.shutdown();

        assertEquals(1, outcomes.stream().filter(Optional::isEmpty).count());
        assertEquals(runs - 1, outcomes.stream().filter(o -> o.equals(Optional.of("representation"))).count());
        assertEquals(List.of(new InMemoryEntryStore.Saved(candidate, entries("representation", ANCHOR))), store.saved());
    }
}
