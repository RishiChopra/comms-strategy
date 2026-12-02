package com.closepf.comms.eligibility.entrystore;

import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.PlannedEntry;
import java.util.List;

/**
 * Where planned entries are kept. A loan counts as already planned when entries were saved for the same loan and
 * the same anchor date, so a run is safe to repeat. The candidate is passed to {@code save} because the store
 * records its anchor date and origin, which a {@link PlannedEntry} does not carry.
 */
public interface EntryStore {

    boolean alreadyPlanned(Candidate candidate);

    void save(Candidate candidate, List<PlannedEntry> entries);
}
