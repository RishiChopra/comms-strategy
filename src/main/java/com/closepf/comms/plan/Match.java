package com.closepf.comms.plan;

import java.util.Map;

/**
 * What a candidate must look like for a strategy to apply, such as {@code context=PL, scenario=REPRESENTATION}.
 * A candidate fits only if it has every one of these keys with exactly these values. There is no default match:
 * a strategy that names nothing is refused.
 */
public record Match(Map<String, String> conditions) {

    public Match {
        if (conditions.isEmpty()) {
            throw new IllegalArgumentException("A match needs at least one condition");
        }
        conditions.forEach((key, value) -> {
            if (key == null || key.isBlank() || value == null || value.isBlank()) {
                throw new IllegalArgumentException("Every condition needs a key and a value: " + key + "=" + value);
            }
        });
        conditions = Map.copyOf(conditions);
    }

    /** The candidate may carry extra attributes; it must carry all of these. */
    public boolean fits(Map<String, String> attributes) {
        return attributes.entrySet().containsAll(conditions.entrySet());
    }
}
