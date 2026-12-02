package com.closepf.comms.frontend.edit;

import com.closepf.comms.strategy.StrategyBook;
import java.util.List;
import java.util.Optional;

/**
 * All the strategies after editing. {@code book} is present only when every strategy is valid, and is then what the
 * simulation should use. {@code changed} says whether any value differs from the configuration.
 */
public record EditedStrategies(List<EditedStrategy> strategies, Optional<StrategyBook> book, boolean changed) {

    public EditedStrategies {
        strategies = List.copyOf(strategies);
    }

    /** Every problem, each starting with the name of its strategy. */
    public List<String> problems() {
        return strategies.stream()
                .flatMap(strategy -> strategy.problems().stream().map(problem -> strategy.name() + ": " + problem))
                .toList();
    }
}
