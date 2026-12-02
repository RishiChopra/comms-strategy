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
            throw new IllegalArgumentException("No strategies configured under communications.strategies");
        }
        return new StrategyBook(properties.stream().map(StrategyBooks::strategy).toList());
    }

    private static Strategy strategy(StrategyProperties properties) {
        try {
            return new Strategy(properties.name(), new Criteria(properties.criteria()), sequence(properties));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IllegalArgumentException("Strategy '" + properties.name() + "': " + e.getMessage(), e);
        }
    }

    private static Sequence sequence(StrategyProperties properties) {
        List<CommunicationProperties> communications = properties.communications() == null ? List.of() : properties.communications();
        return new Sequence(communications.stream().map(StrategyBooks::communication).toList());
    }

    private static Communication communication(CommunicationProperties properties) {
        if (properties.day() == null) {
            throw new IllegalArgumentException("Communication " + properties.code() + " needs a day");
        }
        return new Communication(properties.code(), properties.channel(), properties.day(), properties.template());
    }
}
