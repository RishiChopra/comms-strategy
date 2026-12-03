package com.closepf.comms.eligibility.planstore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.closepf.comms.eligibility.planstore.PlanStore.SaveResult;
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

class InMemoryPlanStoreTest {

    private static final LocalDate ANCHOR = LocalDate.of(2026, 12, 1);
    private static final LoanReference LOAN = new LoanReference("5000012232", "01");
    private static final Strategy REPRESENTATION = Pathways.NON_DIGITAL_REPRESENTATION;
    private static final Strategy TECHNICAL_DEFAULT = Pathways.NON_DIGITAL_TECHNICAL_DEFAULT;

    private final InMemoryPlanStore store = new InMemoryPlanStore();

    /** Every communication of the strategy for this loan, due as the planner would date them from the anchor date. */
    private static List<PlannedEntry> entries(LoanReference loan, Strategy strategy, LocalDate anchor) {
        return strategy.sequence().communications().stream()
                .map(c -> new PlannedEntry(loan, anchor, "AUTOMATED_UNPAIDS", strategy.name(), new ScheduledCommunication(c, c.dueOn(anchor))))
                .toList();
    }

    private static List<PlannedEntry> entries(Strategy strategy, LocalDate anchor) {
        return entries(LOAN, strategy, anchor);
    }

    @Test
    void nothingIsPlannedUntilSomethingIsSaved() {
        assertEquals(Optional.empty(), store.plannedStrategy(LOAN, ANCHOR));
        assertEquals(List.of(), store.saved());
    }

    @Test
    void savingAnUnplannedLoanKeepsTheEntriesAndSaysWhichStrategyItIsPlannedUnder() {
        assertEquals(new SaveResult.Saved(), store.save(entries(REPRESENTATION, ANCHOR)));

        assertEquals(Optional.of("MP_NON_DIGI_REP"), store.plannedStrategy(LOAN, ANCHOR));
        assertEquals(entries(REPRESENTATION, ANCHOR), store.saved());
    }

    @Test
    void savingAgainForTheSameLoanAndAnchorDateSavesNothingAndNamesTheStrategyAlreadyThere() {
        store.save(entries(REPRESENTATION, ANCHOR));

        var result = store.save(entries(TECHNICAL_DEFAULT, ANCHOR));

        assertEquals(new SaveResult.AlreadyPlanned("MP_NON_DIGI_REP"), result);
        assertEquals(entries(REPRESENTATION, ANCHOR), store.saved());
    }

    @Test
    void aDifferentAnchorDateForTheSameLoanIsSaved() {
        var later = ANCHOR.plusDays(30);
        store.save(entries(REPRESENTATION, ANCHOR));

        assertEquals(new SaveResult.Saved(), store.save(entries(REPRESENTATION, later)));

        var both = new ArrayList<>(entries(REPRESENTATION, ANCHOR));
        both.addAll(entries(REPRESENTATION, later));
        assertEquals(both, store.saved());
    }

    @Test
    void aDifferentLoanOnTheSameAnchorDateIsSaved() {
        var other = new LoanReference("5000012233", "01");
        store.save(entries(REPRESENTATION, ANCHOR));

        assertEquals(new SaveResult.Saved(), store.save(entries(other, REPRESENTATION, ANCHOR)));

        assertEquals(Optional.of("MP_NON_DIGI_REP"), store.plannedStrategy(other, ANCHOR));
    }

    @Test
    void thereMustBeEntriesToSave() {
        assertThrows(IllegalArgumentException.class, () -> store.save(List.of()));
    }

    @Test
    void entriesForMoreThanOneLoanOrAnchorDateAreRefusedAndNothingIsSaved() {
        var mixedLoans = new ArrayList<>(entries(REPRESENTATION, ANCHOR));
        mixedLoans.addAll(entries(new LoanReference("5000012233", "01"), REPRESENTATION, ANCHOR));
        var mixedDates = new ArrayList<>(entries(REPRESENTATION, ANCHOR));
        mixedDates.addAll(entries(REPRESENTATION, ANCHOR.plusDays(1)));

        assertThrows(IllegalArgumentException.class, () -> store.save(mixedLoans));
        assertThrows(IllegalArgumentException.class, () -> store.save(mixedDates));
        assertEquals(List.of(), store.saved());
    }

    /** Many threads (as overlapping runs would be) all try to plan the same loan: exactly one may win. */
    @Test
    void whenManyRunsRaceToSaveTheSameLoanExactlyOneWins() throws Exception {
        int runs = 32;
        var start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(runs);
        List<Future<SaveResult>> results = new ArrayList<>();
        for (int i = 0; i < runs; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return store.save(entries(REPRESENTATION, ANCHOR));
            }));
        }
        start.countDown();
        List<SaveResult> outcomes = new ArrayList<>();
        for (Future<SaveResult> result : results) {
            outcomes.add(result.get());
        }
        pool.shutdown();

        assertEquals(1, outcomes.stream().filter(new SaveResult.Saved()::equals).count());
        assertEquals(runs - 1, outcomes.stream().filter(new SaveResult.AlreadyPlanned("MP_NON_DIGI_REP")::equals).count());
        assertEquals(entries(REPRESENTATION, ANCHOR), store.saved());
    }
}
