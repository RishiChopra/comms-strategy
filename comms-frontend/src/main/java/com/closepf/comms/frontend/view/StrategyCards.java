package com.closepf.comms.frontend.view;

import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Turns the strategy book into what the page needs. Plain Java, so it is tested without the web layer. */
public final class StrategyCards {

    private StrategyCards() {
    }

    /** One card per strategy, in the order of the book. */
    public static List<StrategyCard> from(StrategyBook book) {
        return book.strategies().stream().map(StrategyCards::cardFor).toList();
    }

    private static StrategyCard cardFor(Strategy strategy) {
        List<Communication> communications = strategy.sequence().communications();
        int lastDay = communications.getLast().day();
        List<TimelineStep> steps = communications.stream()
                .map(c -> new TimelineStep(c.code(), c.channel(), c.day(), c.template(), offsetPercent(c.day(), lastDay)))
                .toList();
        return new StrategyCard(strategy.name(), conditionsOf(strategy), steps);
    }

    /** Sorted by attribute, so the badges always appear in the same order. */
    private static List<Condition> conditionsOf(Strategy strategy) {
        return strategy.criteria().conditions().entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.naturalOrder()))
                .map(entry -> new Condition(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static int offsetPercent(int day, int lastDay) {
        return lastDay == 0 ? 0 : (int) Math.round(day * 100.0 / lastDay);
    }
}
