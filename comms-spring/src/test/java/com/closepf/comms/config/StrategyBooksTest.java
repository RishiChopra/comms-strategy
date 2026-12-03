package com.closepf.comms.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StrategyBooksTest {

    private static final Map<String, String> CRITERIA = Map.of("context", "PL", "scenario", "REPRESENTATION");

    private static CommunicationProperties letter(String code, Integer day) {
        return new CommunicationProperties(code, Channel.POSTAL, day, "T_" + code);
    }

    private static StrategyProperties strategy(String name, Map<String, String> criteria, CommunicationProperties... communications) {
        return new StrategyProperties(name, criteria, List.of(communications));
    }

    @Test
    void convertsPropertiesIntoAStrategyBookThatSelectsByAttributes() {
        var book = StrategyBooks.from(List.of(strategy("pl-representation", CRITERIA, letter("L1", 3), letter("L2", 10))));

        var selected = book.select(Map.of("context", "PL", "scenario", "REPRESENTATION"));

        assertEquals(new Strategy("pl-representation",
                new Criteria(CRITERIA),
                new Sequence(List.of(
                        new Communication("L1", Channel.POSTAL, 3, "T_L1"),
                        new Communication("L2", Channel.POSTAL, 10, "T_L2")))), selected);
    }

    @Test
    void aCommunicationWithoutATemplateIsAcceptedForAnSmsAndRefusedForAnEmail() {
        var sms = new CommunicationProperties("S1", Channel.SMS, 1, null);
        var email = new CommunicationProperties("E1", Channel.EMAIL, 1, null);

        var book = StrategyBooks.from(List.of(strategy("pl-representation", CRITERIA, sms)));
        var e = assertThrows(IllegalArgumentException.class,
                () -> StrategyBooks.from(List.of(strategy("pl-representation", CRITERIA, email))));

        assertEquals(new Strategy("pl-representation", new Criteria(CRITERIA),
                new Sequence(List.of(new Communication("S1", Channel.SMS, 1, null)))), book.select(CRITERIA));
        assertTrue(e.getMessage().contains("E1 needs a template"));
    }

    @Test
    void aMissingDayIsReportedRatherThanReadAsDayZero() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> StrategyBooks.from(List.of(strategy("pl-representation", CRITERIA, letter("L1", null)))));

        assertTrue(e.getMessage().contains("pl-representation"));
        assertTrue(e.getMessage().contains("L1 needs a day"));
    }

    @Test
    void aStrategyWithoutCommunicationsNamesTheStrategy() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> StrategyBooks.from(List.of(new StrategyProperties("pl-representation", CRITERIA, null))));

        assertTrue(e.getMessage().startsWith("Strategy 'pl-representation'"));
    }

    @Test
    void aStrategyWithoutCriteriaNamesTheStrategy() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> StrategyBooks.from(List.of(strategy("pl-representation", null, letter("L1", 3)))));

        assertTrue(e.getMessage().startsWith("Strategy 'pl-representation'"));
    }

    @Test
    void noStrategiesAtAllIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> StrategyBooks.from(null));
    }
}
