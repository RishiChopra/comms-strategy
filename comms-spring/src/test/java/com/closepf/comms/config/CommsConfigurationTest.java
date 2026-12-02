package com.closepf.comms.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.closepf.comms.strategy.NoApplicableStrategyException;
import java.io.IOException;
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

    @Test
    void yamlBindsAndSelectsEachPlScenario() throws IOException {
        var book = new CommsConfiguration().strategyBook(bind("communications.yml"));

        assertEquals("pl-representation", book.select(Map.of("context", "PL", "scenario", "REPRESENTATION")).name());
        assertEquals("pl-technical-default", book.select(Map.of("context", "PL", "scenario", "TECHNICAL_DEFAULT")).name());
        assertEquals("pl-no-dd-mandate", book.select(Map.of("context", "PL", "scenario", "NO_DD_MANDATE")).name());
    }

    @Test
    void aScenarioWithNoStrategyIsRefused() throws IOException {
        var book = new CommsConfiguration().strategyBook(bind("communications.yml"));

        assertThrows(NoApplicableStrategyException.class,
                () -> book.select(Map.of("context", "CL", "scenario", "REPRESENTATION")));
    }
}
