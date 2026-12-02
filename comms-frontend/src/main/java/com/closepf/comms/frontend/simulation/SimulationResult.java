package com.closepf.comms.frontend.simulation;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The rows of one simulation, in the order of the loans. */
public record SimulationResult(List<ResultRow> rows) {

    public SimulationResult {
        rows = List.copyOf(rows);
    }

    /** How many loans ended in each kind of outcome, every kind listed (with 0 when none) in the order of {@link OutcomeKind}. */
    public Map<OutcomeKind, Long> counts() {
        Map<OutcomeKind, Long> counts = new EnumMap<>(OutcomeKind.class);
        for (OutcomeKind kind : OutcomeKind.values()) {
            counts.put(kind, rows.stream().filter(row -> row.kind() == kind).count());
        }
        return counts;
    }
}
