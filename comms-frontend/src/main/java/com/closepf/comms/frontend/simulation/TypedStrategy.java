package com.closepf.comms.frontend.simulation;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * The trial strategy on the simulation page, as the presenter typed it. Adding or removing a communication gives a new
 * one; nothing is kept on the server and nothing is checked until {@link #problems()} is asked. Only what the core
 * cannot see (text that is not a channel or a number) is checked here; every rule of a strategy is the core's own, and
 * its message is what the presenter is shown.
 */
public final class TypedStrategy {

    private final String name;
    private final String context;
    private final String scenario;
    private final String customerType;
    private final List<TypedStep> steps;

    public TypedStrategy(String name, String context, String scenario, String customerType, List<TypedStep> steps) {
        this.name = clean(name);
        this.context = clean(context);
        this.scenario = clean(scenario);
        this.customerType = clean(customerType);
        this.steps = steps == null ? List.of() : List.copyOf(steps);
    }

    static String clean(String text) {
        return text == null ? "" : text.trim();
    }

    public static TypedStrategy blank() {
        return new TypedStrategy("", "", "", "", List.of(TypedStep.blank()));
    }

    public String getName() {
        return name;
    }

    public String getContext() {
        return context;
    }

    public String getScenario() {
        return scenario;
    }

    public String getCustomerType() {
        return customerType;
    }

    public List<TypedStep> getSteps() {
        return steps;
    }

    public TypedStrategy withBlankStep() {
        List<TypedStep> all = new ArrayList<>(steps);
        all.add(TypedStep.blank());
        return new TypedStrategy(name, context, scenario, customerType, all);
    }

    /** Removes the communication at this position (starting at 0); a position that does not exist changes nothing. */
    public TypedStrategy withoutStep(int index) {
        if (index < 0 || index >= steps.size()) return this;
        List<TypedStep> remaining = new ArrayList<>(steps);
        remaining.remove(index);
        return new TypedStrategy(name, context, scenario, customerType, remaining);
    }

    /** True when nothing has been typed at all, which means no trial strategy is wanted. */
    public boolean isEmpty() {
        return name.isEmpty() && context.isEmpty() && scenario.isEmpty() && customerType.isEmpty()
                && steps.stream().allMatch(TypedStep::isBlank);
    }

    /** What is wrong with this strategy, in plain words; empty when it can be tried. */
    public List<String> problems() {
        List<String> problems = textProblems();
        if (problems.isEmpty()) {
            try {
                toStrategy();
            } catch (IllegalArgumentException e) {
                problems.add(e.getMessage());
            }
        }
        return problems;
    }

    private List<String> textProblems() {
        List<String> problems = new ArrayList<>();
        if (name.isEmpty()) problems.add("strategy name is required");
        if (context.isEmpty()) problems.add("context is required");
        if (scenario.isEmpty()) problems.add("scenario is required");
        if (customerType.isEmpty()) problems.add("customer type is required");
        if (steps.isEmpty()) problems.add("at least one communication is required");
        IntStream.range(0, steps.size()).forEach(i -> stepProblems(i + 1, steps.get(i), problems));
        return problems;
    }

    private static void stepProblems(int number, TypedStep step, List<String> problems) {
        String prefix = "communication " + number + ": ";
        if (step.code().isEmpty()) problems.add(prefix + "code is required");
        if (channelOf(step.channel()) == null) problems.add(prefix + "channel must be one of " + List.of(Channel.values()));
        if (!isWholeNumber(step.day())) problems.add(prefix + "day must be a whole number such as 0 or 6");
    }

    private static Channel channelOf(String text) {
        try {
            return Channel.valueOf(text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static boolean isWholeNumber(String text) {
        try {
            Integer.parseInt(text);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /** Only for a strategy whose text is sound; the core refuses anything else with its own message. */
    public Strategy toStrategy() {
        List<Communication> communications = steps.stream()
                .map(step -> new Communication(step.code(), channelOf(step.channel()), Integer.parseInt(step.day()), step.template()))
                .toList();
        return new Strategy(name,
                new Criteria(Map.of("context", context, "scenario", scenario, TypedLoan.CUSTOMER_TYPE, customerType)),
                new Sequence(communications));
    }
}
