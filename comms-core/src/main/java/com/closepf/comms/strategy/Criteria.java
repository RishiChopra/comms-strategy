package com.closepf.comms.strategy;

import java.util.Map;

/**
 * When a strategy applies, such as {@code context=PL, scenario=REPRESENTATION, customer-type=DIGITAL}.
 * A candidate meets the criteria only if it has every one of these keys with exactly these values. There are no
 * default criteria: a strategy that names nothing is refused.
 */
public record Criteria(Map<String, String> conditions) {

    public Criteria {
        requireValid(conditions);
        conditions = Map.copyOf(conditions);
    }

    /** The candidate may carry extra attributes; it must carry all of these. */
    public boolean accepts(Map<String, String> attributes) {
        return attributes.entrySet().containsAll(conditions.entrySet());
    }

    private static void requireValid(Map<String, String> conditions) {
        if (conditions == null || conditions.isEmpty()) {
            throw new IllegalArgumentException("Criteria need at least one condition");
        }
        for (Map.Entry<String, String> condition : conditions.entrySet()) {
            if (isBlank(condition.getKey()) || isBlank(condition.getValue())) {
                throw new IllegalArgumentException("Every condition needs a key and a value: " + condition);
            }
        }
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
