package com.closepf.comms.frontend.simulation;

import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The strategies one simulation runs with: the configured ones, plus the trial strategy when the presenter typed one.
 * The trial strategy lives only for that run; the configuration is never changed.
 */
public final class StrategiesToTry {

    private final StrategyBook configured;
    private final TypedStrategy trial;

    public StrategiesToTry(StrategyBook configured, TypedStrategy trial) {
        this.configured = configured;
        this.trial = trial;
    }

    /** What stops the trial strategy being used, in the core's words; empty when there is none or it can be used. */
    public List<String> problems() {
        if (trial.isEmpty()) return List.of();
        List<String> own = trial.problems();
        if (!own.isEmpty()) return own;
        try {
            withTrial();
            return List.of();
        } catch (IllegalArgumentException e) {
            return List.of(e.getMessage());
        }
    }

    /** The trial strategy, only when one was typed and {@link #problems()} is empty. */
    public Optional<Strategy> trialStrategy() {
        return trial.isEmpty() || !problems().isEmpty() ? Optional.empty() : Optional.of(trial.toStrategy());
    }

    /** Only when {@link #problems()} is empty. */
    public StrategyBook book() {
        return trial.isEmpty() ? configured : withTrial();
    }

    private StrategyBook withTrial() {
        List<Strategy> all = new ArrayList<>(configured.strategies());
        all.add(trial.toStrategy());
        return new StrategyBook(all);
    }
}
