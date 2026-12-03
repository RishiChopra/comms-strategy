package com.closepf.comms.strategy;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * All the strategies of one process, and the way to find the one that applies to a candidate.
 *
 * <p>Two rules, checked when the book is built, make the choice unambiguous without any ranking:
 * every strategy's criteria test the same attributes (for example always {@code context}, {@code scenario} and {@code customer-type}), and no two
 * strategies have the same values. Then at most one strategy can fit any candidate.
 */
public record StrategyBook(List<Strategy> strategies) {

    public StrategyBook {
        strategies = List.copyOf(strategies);
        if (strategies.isEmpty()) {
            throw new IllegalArgumentException("A process needs at least one strategy");
        }
        requireUniqueNames(strategies);
        requireSameAttributes(strategies);
        requireDistinctCriteria(strategies);
    }

    /** The strategy whose criteria this candidate meets. A candidate that meets none of the criteria is refused, so it can be reported. */
    public Strategy select(Map<String, String> attributes) {
        return strategies.stream()
                .filter(strategy -> strategy.criteria().accepts(attributes))
                .findFirst()
                .orElseThrow(() -> new NoApplicableStrategyException(attributes));
    }

    private static void requireUniqueNames(List<Strategy> strategies) {
        List<String> names = strategies.stream().map(Strategy::name).toList();
        if (names.stream().distinct().count() != names.size()) {
            throw new IllegalArgumentException("Strategy names must be unique: " + names);
        }
    }

    private static void requireSameAttributes(List<Strategy> strategies) {
        Set<String> expected = strategies.getFirst().criteria().conditions().keySet();
        strategies.stream()
                .filter(s -> !s.criteria().conditions().keySet().equals(expected))
                .findFirst()
                .ifPresent(s -> {
                    throw new IllegalArgumentException("Strategy '" + s.name() + "' tests "
                            + s.criteria().conditions().keySet() + " but the others test " + expected);
                });
    }

    private static void requireDistinctCriteria(List<Strategy> strategies) {
        if (strategies.stream().map(Strategy::criteria).distinct().count() != strategies.size()) {
            throw new IllegalArgumentException("Two strategies have the same criteria");
        }
    }
}
