package com.closepf.comms.eligibility.entrystore;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.PlannedEntry;
import java.util.List;
import java.util.Optional;

/**
 * Where planned entries are kept. A loan is planned once for each anchor date, under one strategy: the same loan and
 * the same anchor date are "already planned", so a run is safe to repeat. The candidate is passed to
 * {@code saveUnlessPlanned} because the store records its anchor date and origin, which a {@link PlannedEntry} does not carry.
 *
 * <p>Two runs can overlap (the job is scheduled several times a day), so looking and then saving is not safe on its own:
 * both could find nothing and both save. {@link #saveUnlessPlanned} is therefore a single step that cannot be raced; the
 * Oracle store gets this from a unique key on the loan, the anchor date and the communication code.
 */
public interface EntryStore {

    /**
     * The strategy this loan is already planned under for this candidate's anchor date, if any. A cheap look that lets the run
     * skip a planned loan before the rules are asked; it can be out of date by the time of the save, so it is not the guard.
     */
    Optional<String> plannedStrategy(Candidate candidate);

    /**
     * Saves the entries unless the loan is already planned for this anchor date, as one indivisible step. Returns empty when
     * the entries were saved; otherwise nothing is saved and the result is the strategy the loan is already planned under.
     */
    Optional<String> saveUnlessPlanned(Candidate candidate, List<PlannedEntry> entries);
}
