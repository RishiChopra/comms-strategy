package com.closepf.comms.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.StrategyBook;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.ClassPathResource;

/**
 * Starts the real Spring configuration over the real {@code communications.yml}, the way a job does, and checks the
 * promise that a bad configuration stops startup before any data is touched.
 */
class CommsConfigurationTest {

    /** The one real configuration file, loaded like Spring Boot loads a YAML file. */
    private static final ApplicationContextInitializer<ConfigurableApplicationContext> REAL_YAML = context -> {
        try {
            new YamlPropertySourceLoader().load("communications.yml", new ClassPathResource("communications.yml"))
                    .forEach(context.getEnvironment().getPropertySources()::addLast);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    };

    private final ApplicationContextRunner runner = new ApplicationContextRunner().withUserConfiguration(CommsConfiguration.class);

    private static String messagesOf(Throwable failure) {
        var messages = new StringBuilder();
        for (Throwable t = failure; t != null; t = t.getCause()) {
            messages.append(t.getMessage()).append(" | ");
        }
        return messages.toString();
    }

    /** One valid SMS step on a strategy, with the extra properties the test wants to break. */
    private ApplicationContextRunner withStrategy(String... extraProperties) {
        var base = new String[] {
                "communication.strategies[0].name=MP_DIGI_REP",
                "communication.strategies[0].criteria.context=PL",
                "communication.strategies[0].criteria.scenario=REPRESENTATION",
                "communication.strategies[0].criteria.customer-type=DIGITAL",
                "communication.strategies[0].sequence[0].code=MP_DIGI_REP_02",
                "communication.strategies[0].sequence[0].channel=SMS",
                "communication.strategies[0].sequence[0].day=1"};
        return runner.withPropertyValues(base).withPropertyValues(extraProperties);
    }

    @Test
    void theRealYamlStartsAndBuildsExactlyTheFourPathways() {
        runner.withInitializer(REAL_YAML).run(context -> {
            assertNull(context.getStartupFailure());
            assertEquals(Pathways.BOOK, context.getBean(StrategyBook.class));
        });
    }

    @Test
    void aStrategyThatBreaksACoreRuleStopsStartupAndNamesTheCommunication() {
        withStrategy("communication.strategies[0].sequence[1].code=MP_DIGI_REP_01",
                "communication.strategies[0].sequence[1].channel=EMAIL",
                "communication.strategies[0].sequence[1].day=1").run(context -> {
            assertNotNull(context.getStartupFailure());
            assertTrue(messagesOf(context.getStartupFailure()).contains("Strategy 'MP_DIGI_REP': Communication MP_DIGI_REP_01 needs a template"));
        });
    }

    @Test
    void aMisspeltKeyStopsStartupInsteadOfBeingIgnored() {
        withStrategy("communication.strategies[0].sequence[0].temlate=CBP-AR-E-MP").run(context -> {
            assertNotNull(context.getStartupFailure());
            assertTrue(messagesOf(context.getStartupFailure()).contains("temlate"));
        });
    }

    @Test
    void aChannelTheCoreDoesNotKnowStopsStartup() {
        withStrategy("communication.strategies[0].sequence[0].channel=FAX").run(context -> {
            assertNotNull(context.getStartupFailure());
            assertTrue(messagesOf(context.getStartupFailure()).contains("FAX"));
        });
    }

    @Test
    void aDayThatIsNotANumberStopsStartup() {
        withStrategy("communication.strategies[0].sequence[0].day=first").run(context -> {
            assertNotNull(context.getStartupFailure());
            assertTrue(messagesOf(context.getStartupFailure()).contains("first"));
        });
    }

    @Test
    void aValidSingleStrategyStartsWithoutTheRealYaml() {
        withStrategy().run(context -> assertNull(context.getStartupFailure()));
    }
}
