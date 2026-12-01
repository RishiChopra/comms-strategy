package com.closepf.comms.plan;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * All the strategies of one process, and the way to find the one that fits a candidate.
 *
 * <p>Two rules, checked when the book is built, make the choice unambiguous without any ranking:
 * every strategy tests the same attributes (for example always {@code context} and {@code scenario}), and no two
 * strategies test the same values. Then at most one strategy can fit any candidate.
 */
public record StrategyBook(List<Strategy> strategies) {

    public StrategyBook {
        strategies = List.copyOf(strategies);
        if (strategies.isEmpty()) {
            throw new IllegalArgumentException("A process needs at least one strategy");
        }
        requireUniqueNames(strategies);
        requireSameAttributes(strategies);
        requireDistinctMatches(strategies);
    }

    /** The strategy this candidate fits. A candidate that fits none is refused, so it can be reported. */
    public Strategy select(Map<String, String> attributes) {
        return strategies.stream()
                .filter(strategy -> strategy.match().fits(attributes))
                .findFirst()
                .orElseThrow(() -> new NoMatchingStrategyException(attributes));
    }

    private static void requireUniqueNames(List<Strategy> strategies) {
        List<String> names = strategies.stream().map(Strategy::name).toList();
        if (names.stream().distinct().count() != names.size()) {
            throw new IllegalArgumentException("Strategy names must be unique: " + names);
        }
    }

    private static void requireSameAttributes(List<Strategy> strategies) {
        Set<String> expected = strategies.getFirst().match().conditions().keySet();
        strategies.stream()
                .filter(s -> !s.match().conditions().keySet().equals(expected))
                .findFirst()
                .ifPresent(s -> {
                    throw new IllegalArgumentException("Strategy '" + s.name() + "' tests "
                            + s.match().conditions().keySet() + " but the others test " + expected);
                });
    }

    private static void requireDistinctMatches(List<Strategy> strategies) {
        if (strategies.stream().map(Strategy::match).distinct().count() != strategies.size()) {
            throw new IllegalArgumentException("Two strategies have the same match");
        }
    }
}
