package com.closepf.comms.frontend.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StrategyCardsTest {

    private static Strategy strategy(String name, String scenario, Communication... communications) {
        return new Strategy(name, new Criteria(Map.of("context", "PL", "scenario", scenario)),
                new Sequence(List.of(communications)));
    }

    private static Communication letter(String code, int day, String template) {
        return new Communication(code, Channel.POSTAL, day, template);
    }

    @Test
    void eachStrategyBecomesACardInTheOrderOfTheBook() {
        var book = new StrategyBook(List.of(
                strategy("pl-representation", "REPRESENTATION", letter("REP-1", 3, "T1"), letter("REP-2", 10, "T2")),
                strategy("pl-no-dd-mandate", "NO_DD_MANDATE", letter("MAN-1", 2, "T3"))));

        assertEquals(List.of(
                new StrategyCard("pl-representation",
                        List.of(new Condition("context", "PL"), new Condition("scenario", "REPRESENTATION")),
                        List.of(new TimelineStep("REP-1", Channel.POSTAL, 3, "T1", 30),
                                new TimelineStep("REP-2", Channel.POSTAL, 10, "T2", 100))),
                new StrategyCard("pl-no-dd-mandate",
                        List.of(new Condition("context", "PL"), new Condition("scenario", "NO_DD_MANDATE")),
                        List.of(new TimelineStep("MAN-1", Channel.POSTAL, 2, "T3", 100)))),
                StrategyCards.from(book));
    }

    @Test
    void aStepSitsAtItsDayAsAPercentageOfTheLastDayRoundedToTheNearestWholeNumber() {
        var book = new StrategyBook(List.of(
                strategy("s", "REPRESENTATION", letter("A", 1, "T"), letter("B", 2, "T"), letter("C", 3, "T"))));

        assertEquals(List.of(
                new TimelineStep("A", Channel.POSTAL, 1, "T", 33),
                new TimelineStep("B", Channel.POSTAL, 2, "T", 67),
                new TimelineStep("C", Channel.POSTAL, 3, "T", 100)),
                StrategyCards.from(book).getFirst().steps());
    }

    @Test
    void aSingleCommunicationOnDayZeroSitsAtTheStartWithoutDividingByZero() {
        var book = new StrategyBook(List.of(strategy("s", "REPRESENTATION", letter("A", 0, "T"))));

        assertEquals(List.of(new TimelineStep("A", Channel.POSTAL, 0, "T", 0)),
                StrategyCards.from(book).getFirst().steps());
    }
}
