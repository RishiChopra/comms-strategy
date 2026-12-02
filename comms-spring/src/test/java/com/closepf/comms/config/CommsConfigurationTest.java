package com.closepf.comms.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.NoApplicableStrategyException;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

/** Binds the real YAML file the way Spring Boot does, then checks the strategies it selects. */
class CommsConfigurationTest {

    private static CommunicationSettings bind(String resource) throws IOException {
        var environment = new StandardEnvironment();
        new YamlPropertySourceLoader().load(resource, new ClassPathResource(resource))
                .forEach(environment.getPropertySources()::addLast);
        return new Binder(ConfigurationPropertySources.get(environment))
                .bind("communication", CommunicationSettings.class).get();
    }

    private static Strategy strategy(String name, String scenario, Communication... sequence) {
        return new Strategy(name, new Criteria(Map.of("context", "PL", "scenario", scenario)), new Sequence(List.of(sequence)));
    }

    @Test
    void yamlBindsAndSelectsEachPlScenario() throws IOException {
        var book = new CommsConfiguration().strategyBook(bind("communications.yml"));

        assertEquals(strategy("pl-representation", "REPRESENTATION",
                        new Communication("REP-1", Channel.LETTER, 3, "PL_REP_1"),
                        new Communication("REP-2", Channel.LETTER, 10, "PL_REP_2")),
                book.select(Map.of("context", "PL", "scenario", "REPRESENTATION")));
        assertEquals(strategy("pl-technical-default", "TECHNICAL_DEFAULT",
                        new Communication("TD-1", Channel.LETTER, 5, "PL_TD_1"),
                        new Communication("TD-2", Channel.LETTER, 14, "PL_TD_2")),
                book.select(Map.of("context", "PL", "scenario", "TECHNICAL_DEFAULT")));
        assertEquals(strategy("pl-no-dd-mandate", "NO_DD_MANDATE",
                        new Communication("MAN-1", Channel.LETTER, 2, "PL_MAN_1"),
                        new Communication("MAN-2", Channel.LETTER, 12, "PL_MAN_2")),
                book.select(Map.of("context", "PL", "scenario", "NO_DD_MANDATE")));
    }

    @Test
    void aScenarioWithNoStrategyIsRefused() throws IOException {
        var book = new CommsConfiguration().strategyBook(bind("communications.yml"));

        assertThrows(NoApplicableStrategyException.class,
                () -> book.select(Map.of("context", "CL", "scenario", "REPRESENTATION")));
    }
}
