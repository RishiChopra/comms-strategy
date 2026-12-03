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

    private static Strategy strategy(String name, String scenario, String customerType, Communication... sequence) {
        return new Strategy(name,
                new Criteria(Map.of("context", "PL", "scenario", scenario, "customer-type", customerType)),
                new Sequence(List.of(sequence)));
    }

    private static Communication email(String code, int day, String template) {
        return new Communication(code, Channel.EMAIL, day, template);
    }

    private static Communication sms(String code, int day) {
        return new Communication(code, Channel.SMS, day, null);
    }

    private static Communication dial(String code, int day) {
        return new Communication(code, Channel.OUTBOUND_DIAL, day, null);
    }

    private static Communication postal(String code, int day, String template) {
        return new Communication(code, Channel.POSTAL, day, template);
    }

    @Test
    void yamlBindsAndSelectsTheDigitalRepresentationPathway() throws IOException {
        var book = new CommsConfiguration().strategyBook(bind("communications.yml"));

        assertEquals(strategy("MP_DIGI_REP", "REPRESENTATION", "DIGITAL",
                        email("MP_DIGI_REP_01", 1, "CBP-AR-E-MP"), sms("MP_DIGI_REP_02", 1),
                        email("MP_DIGI_REP_03", 6, "CBP-AR-E-REM1"), sms("MP_DIGI_REP_04", 6),
                        dial("MP_DIGI_REP_05", 8), postal("MP_DIGI_REP_06", 11, "CBP-AR-NOD"),
                        email("MP_DIGI_REP_07", 14, "CBP-AR-E-REM2"), sms("MP_DIGI_REP_08", 14),
                        dial("MP_DIGI_REP_09", 17), email("MP_DIGI_REP_10", 21, "CBP-AR-E-REM3"),
                        sms("MP_DIGI_REP_11", 21), sms("MP_DIGI_REP_12", 24)),
                book.select(Map.of("context", "PL", "scenario", "REPRESENTATION", "customer-type", "DIGITAL")));
    }

    @Test
    void yamlBindsAndSelectsTheNonDigitalRepresentationPathway() throws IOException {
        var book = new CommsConfiguration().strategyBook(bind("communications.yml"));

        assertEquals(strategy("MP_NON_DIGI_REP", "REPRESENTATION", "NON_DIGITAL",
                        postal("MP_NON_DIGI_REP_01", 1, "CBP-AR-MP"), sms("MP_NON_DIGI_REP_02", 1),
                        postal("MP_NON_DIGI_REP_03", 6, "CBP-AR-REM1"), sms("MP_NON_DIGI_REP_04", 6),
                        dial("MP_NON_DIGI_REP_05", 8), postal("MP_NON_DIGI_REP_06", 11, "CBP-AR-NOD"),
                        sms("MP_NON_DIGI_REP_07", 14), dial("MP_NON_DIGI_REP_08", 17),
                        postal("MP_NON_DIGI_REP_09", 21, "CBP-AR-REM3"), sms("MP_NON_DIGI_REP_10", 21),
                        sms("MP_NON_DIGI_REP_11", 24)),
                book.select(Map.of("context", "PL", "scenario", "REPRESENTATION", "customer-type", "NON_DIGITAL")));
    }

    @Test
    void everyTechnicalDefaultPathwayIsSelectedByItsScenarioAndCustomerType() throws IOException {
        var book = new CommsConfiguration().strategyBook(bind("communications.yml"));

        assertEquals("MP_DIGI_TECD", book.select(Map.of("context", "PL", "scenario", "TECHNICAL_DEFAULT", "customer-type", "DIGITAL")).name());
        assertEquals("MP_NON_DIGI_TECD", book.select(Map.of("context", "PL", "scenario", "TECHNICAL_DEFAULT", "customer-type", "NON_DIGITAL")).name());
    }

    @Test
    void aScenarioWithNoStrategyIsRefused() throws IOException {
        var book = new CommsConfiguration().strategyBook(bind("communications.yml"));

        assertThrows(NoApplicableStrategyException.class,
                () -> book.select(Map.of("context", "CL", "scenario", "REPRESENTATION", "customer-type", "DIGITAL")));
        assertThrows(NoApplicableStrategyException.class,
                () -> book.select(Map.of("context", "PL", "scenario", "NO_DD_MANDATE", "customer-type", "DIGITAL")));
    }
}
