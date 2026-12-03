package com.closepf.comms.plan;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Where plans are kept. A loan is planned once for each anchor date, under one strategy: the same loan and the same anchor
 * date are "already planned", so a run is safe to repeat. A store serves one process (arrears or shortfall), chosen when it
 * is created, so the same loan in two processes never meets.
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
     * @throws IllegalArgumentException when the entries are not one plan, see {@link PlanEntries#requireOnePlan}
     */
    SaveResult save(List<PlannedEntry> entries);
}
