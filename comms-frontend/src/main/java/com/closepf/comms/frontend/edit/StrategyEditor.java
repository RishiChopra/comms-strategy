package com.closepf.comms.frontend.edit;

import com.closepf.comms.frontend.view.StrategyCards;
import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Applies typed values to the configured strategies and checks them with the real rules: it builds the real
 * {@link Communication} and {@link Sequence}, so the messages are the core's own and the rules cannot drift.
 * Only the channel, day and template can change; the code and the criteria always stay as configured.
 */
public final class StrategyEditor {

    private StrategyEditor() {
    }

    public static EditedStrategies apply(StrategyBook original, StrategyEdits edits) {
        List<EditedStrategy> edited = new ArrayList<>();
        List<Strategy> valid = new ArrayList<>();
        boolean changed = false;
        for (int i = 0; i < original.strategies().size(); i++) {
            Strategy strategy = original.strategies().get(i);
            List<StepEdit> typed = i < edits.strategies().size() ? edits.strategies().get(i).steps() : List.of();
            List<StepRow> rows = rowsOf(strategy, typed);
            changed |= !rows.equals(rowsOf(strategy, List.of()));

            List<String> problems = new ArrayList<>();
            Optional<Strategy> rebuilt = rebuild(strategy, rows, problems);
            rebuilt.ifPresent(valid::add);
            edited.add(new EditedStrategy(strategy.name(), StrategyCards.conditionsOf(strategy), rows, problems,
                    rebuilt.map(s -> StrategyCards.of(s).steps()).orElse(List.of())));
        }
        Optional<StrategyBook> book = valid.size() == original.strategies().size()
                ? Optional.of(new StrategyBook(valid))
                : Optional.empty();
        return new EditedStrategies(edited, book, changed);
    }

    /**
     * The typed value where there is one, otherwise the configured value. Typed communications beyond the configured ones
     * are the ones the presenter added, and they bring their own code.
     */
    private static List<StepRow> rowsOf(Strategy strategy, List<StepEdit> typed) {
        List<Communication> communications = strategy.sequence().communications();
        List<StepRow> rows = new ArrayList<>();
        for (int j = 0; j < communications.size(); j++) {
            Communication c = communications.get(j);
            StepEdit edit = j < typed.size() ? typed.get(j) : new StepEdit(c.code(), c.channel().name(), String.valueOf(c.day()), c.template());
            rows.add(new StepRow(c.code(), edit.channel(), edit.day(), edit.template()));
        }
        for (int j = communications.size(); j < typed.size(); j++) {
            StepEdit added = typed.get(j);
            rows.add(new StepRow(added.code(), added.channel(), added.day(), added.template()));
        }
        return rows;
    }

    /**
     * Adds one communication at the end of a strategy, keeping everything typed so far. It continues the series: the code and
     * the template count on (REP-2 and PL_REP_2 become REP-3 and PL_REP_3), the channel is copied, and the day is a week later.
     * They are only a starting point for the presenter to change. An unknown strategy position changes nothing.
     */
    public static StrategyEdits addCommunication(StrategyBook original, StrategyEdits edits, int strategyIndex) {
        if (strategyIndex < 0 || strategyIndex >= original.strategies().size()) {
            return edits;
        }
        List<EditedStrategy> current = apply(original, edits).strategies();
        List<StrategyEdit> all = new ArrayList<>();
        for (int i = 0; i < current.size(); i++) {
            List<StepEdit> steps = new ArrayList<>();
            current.get(i).rows().forEach(row -> steps.add(new StepEdit(row.code(), row.channel(), row.day(), row.template())));
            if (i == strategyIndex) {
                steps.add(continuing(current.get(i).rows()));
            }
            all.add(new StrategyEdit(steps));
        }
        return new StrategyEdits(all);
    }

    private static StepEdit continuing(List<StepRow> rows) {
        StepRow last = rows.getLast();
        List<String> codes = rows.stream().map(StepRow::code).toList();
        String code = NextInSeries.of(last.code());
        while (codes.contains(code)) {
            code = NextInSeries.of(code);
        }
        return new StepEdit(code, last.channel(), aWeekAfter(last.day()), NextInSeries.of(last.template()));
    }

    /** Empty when the last day is not a number, so the presenter is asked for one instead of being given a guess. */
    private static String aWeekAfter(String day) {
        try {
            return String.valueOf(Integer.parseInt(day) + 7);
        } catch (NumberFormatException e) {
            return "";
        }
    }

    private static Optional<Strategy> rebuild(Strategy strategy, List<StepRow> rows, List<String> problems) {
        List<Communication> communications = new ArrayList<>();
        for (StepRow row : rows) {
            try {
                communications.add(communicationOf(row));
            } catch (IllegalArgumentException e) {
                problems.add(e.getMessage());
            }
        }
        if (!problems.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new Strategy(strategy.name(), strategy.criteria(), new Sequence(communications)));
        } catch (IllegalArgumentException e) {
            problems.add(e.getMessage());
            return Optional.empty();
        }
    }

    private static Communication communicationOf(StepRow row) {
        return new Communication(row.code(), channelOf(row), dayOf(row), row.template());
    }

    private static Channel channelOf(StepRow row) {
        try {
            return Channel.valueOf(row.channel());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Communication " + row.code() + " has an unknown channel: '" + row.channel() + "'");
        }
    }

    private static int dayOf(StepRow row) {
        try {
            return Integer.parseInt(row.day());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Communication " + row.code() + " needs its day as a whole number");
        }
    }
}
