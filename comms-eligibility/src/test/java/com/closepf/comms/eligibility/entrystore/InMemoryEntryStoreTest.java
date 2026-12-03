package com.closepf.comms.eligibility.entrystore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.ScheduledCommunication;
import com.closepf.comms.strategy.Strategy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class InMemoryEntryStoreTest {

    private static final LocalDate ANCHOR = LocalDate.of(2026, 12, 1);
    private static final LoanReference LOAN = new LoanReference("5000012232", "01");

    private final InMemoryEntryStore store = new InMemoryEntryStore();

    private static final Strategy REPRESENTATION = Pathways.NON_DIGITAL_REPRESENTATION;
    private static final Strategy TECHNICAL_DEFAULT = Pathways.NON_DIGITAL_TECHNICAL_DEFAULT;

    private static Candidate candidate(LocalDate anchor) {
        return new Candidate(LOAN, anchor, "AUTOMATED_UNPAIDS", Pathways.attributes("REPRESENTATION", "NON_DIGITAL"));
    }

    /** Every communication of the strategy for this loan, due its day after the anchor date. */
    private static List<PlannedEntry> entries(Strategy strategy, LocalDate anchor) {
        return strategy.sequence().communications().stream()
                .map(c -> new PlannedEntry(LOAN, strategy.name(), new ScheduledCommunication(c, anchor.plusDays(c.day()))))
                .toList();
    }

    @Test
    void nothingIsPlannedUntilSomethingIsSaved() {
        assertEquals(Optional.empty(), store.plannedStrategy(candidate(ANCHOR)));
        assertEquals(List.of(), store.saved());
    }

    @Test
    void savingAnUnplannedLoanKeepsTheEntriesAndSaysWhichStrategyItIsPlannedUnder() {
        var candidate = candidate(ANCHOR);

        assertEquals(Optional.empty(), store.saveUnlessPlanned(candidate, entries(REPRESENTATION, ANCHOR)));

        assertEquals(Optional.of("MP_NON_DIGI_REP"), store.plannedStrategy(candidate));
        assertEquals(List.of(new InMemoryEntryStore.Saved(candidate, entries(REPRESENTATION, ANCHOR))), store.saved());
    }

    @Test
    void savingAgainForTheSameLoanAndAnchorDateSavesNothingAndNamesTheStrategyAlreadyThere() {
        var candidate = candidate(ANCHOR);
        store.saveUnlessPlanned(candidate, entries(REPRESENTATION, ANCHOR));

        var result = store.saveUnlessPlanned(candidate, entries(TECHNICAL_DEFAULT, ANCHOR));

        assertEquals(Optional.of("MP_NON_DIGI_REP"), result);
        assertEquals(List.of(new InMemoryEntryStore.Saved(candidate, entries(REPRESENTATION, ANCHOR))), store.saved());
    }

    @Test
    void aDifferentAnchorDateForTheSameLoanIsSaved() {
        var first = candidate(ANCHOR);
        var later = candidate(ANCHOR.plusDays(30));
        store.saveUnlessPlanned(first, entries(REPRESENTATION, ANCHOR));

        assertEquals(Optional.empty(), store.saveUnlessPlanned(later, entries(REPRESENTATION, ANCHOR.plusDays(30))));

        assertEquals(List.of(new InMemoryEntryStore.Saved(first, entries(REPRESENTATION, ANCHOR)),
                new InMemoryEntryStore.Saved(later, entries(REPRESENTATION, ANCHOR.plusDays(30)))), store.saved());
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
                return store.saveUnlessPlanned(candidate, entries(REPRESENTATION, ANCHOR));
            }));
        }
        start.countDown();
        List<Optional<String>> outcomes = new ArrayList<>();
        for (Future<Optional<String>> result : results) {
            outcomes.add(result.get());
        }
        pool.shutdown();

        assertEquals(1, outcomes.stream().filter(Optional::isEmpty).count());
        assertEquals(runs - 1, outcomes.stream().filter(o -> o.equals(Optional.of("MP_NON_DIGI_REP"))).count());
        assertEquals(List.of(new InMemoryEntryStore.Saved(candidate, entries(REPRESENTATION, ANCHOR))), store.saved());
    }
}
