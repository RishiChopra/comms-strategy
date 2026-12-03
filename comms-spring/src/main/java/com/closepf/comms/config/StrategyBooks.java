package com.closepf.comms.config;

import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.List;

/** Turns configuration as written into the core classes. The core does the validating; this adds which strategy was wrong. */
final class StrategyBooks {

    private StrategyBooks() {
    }

    static StrategyBook from(List<StrategyProperties> properties) {
        if (properties == null) {
            throw new IllegalArgumentException("No strategies configured under communication.strategies");
        }
        if (properties.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("An entry under communication.strategies is empty");
        }
        return new StrategyBook(properties.stream().map(StrategyBooks::strategy).toList());
    }

    private static Strategy strategy(StrategyProperties properties) {
        try {
            return new Strategy(properties.name(), new Criteria(properties.criteria()), sequence(properties));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Strategy '" + properties.name() + "': " + e.getMessage(), e);
        }
    }

    private static Sequence sequence(StrategyProperties properties) {
        List<CommunicationProperties> sequence = properties.sequence() == null ? List.of() : properties.sequence();
        return new Sequence(sequence.stream().map(StrategyBooks::communication).toList());
    }

    private static Communication communication(CommunicationProperties properties) {
        if (properties == null) {
            throw new IllegalArgumentException("An entry in the sequence is empty");
        }
        if (properties.day() == null) {
            throw new IllegalArgumentException("Communication " + properties.code() + " needs a day");
        }
        return new Communication(properties.code(), properties.channel(), properties.day(), properties.template());
    }
}
