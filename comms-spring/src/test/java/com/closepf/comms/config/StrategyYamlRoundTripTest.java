package com.closepf.comms.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.strategy.StrategyBook;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.env.StandardEnvironment;

/** What is written must be read back as the same strategies: the file is only useful if the jobs load it unchanged. */
class StrategyYamlRoundTripTest {

    private static StrategyBook load(Resource resource) throws IOException {
        var environment = new StandardEnvironment();
        new YamlPropertySourceLoader().load("strategies", resource).forEach(environment.getPropertySources()::addLast);
        var settings = new Binder(ConfigurationPropertySources.get(environment))
                .bind("communication", CommunicationSettings.class).get();
        return StrategyBooks.from(settings.strategies());
    }

    @Test
    void theConfiguredStrategiesWrittenAndReadBackAreTheSameStrategies() throws IOException {
        var configured = load(new ClassPathResource("communications.yml"));

        var written = StrategyYaml.of(configured);

        assertEquals(configured, load(new ByteArrayResource(written.getBytes(StandardCharsets.UTF_8))));
    }
}
