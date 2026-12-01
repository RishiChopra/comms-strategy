package com.closepf.comms.strategy;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StrategyBookTest {

    private static Sequence letters(String code) {
        return new Sequence(List.of(new Communication(code, Channel.LETTER, 5, "t")));
    }

    private static Criteria criteria(String context, String scenario) {
        return new Criteria(Map.of("context", context, "scenario", scenario));
    }

    private static final Strategy PL_REPRESENTATION = new Strategy("pl-representation", criteria("PL", "REPRESENTATION"), letters("A"));
    private static final Strategy CL_REPRESENTATION = new Strategy("cl-representation", criteria("CL", "REPRESENTATION"), letters("B"));
    private static final Strategy PL_DEFAULT = new Strategy("pl-default", criteria("PL", "DEFAULT"), letters("C"));
    private static final Strategy CL_DEFAULT = new Strategy("cl-default", criteria("CL", "DEFAULT"), letters("D"));

    private final StrategyBook book = new StrategyBook(List.of(PL_REPRESENTATION, CL_REPRESENTATION, PL_DEFAULT, CL_DEFAULT));

    // ---- selection ----

    @Test
    void eachCandidateGetsTheStrategyWhoseCriteriaItMeets() {
        assertEquals("pl-representation", book.select(Map.of("context", "PL", "scenario", "REPRESENTATION")).name());
        assertEquals("cl-default", book.select(Map.of("context", "CL", "scenario", "DEFAULT")).name());
    }

    @Test
    void aCandidateThatMeetsNoCriteriaIsRefused() {
        assertThrows(NoApplicableStrategyException.class, () -> book.select(Map.of("context", "PL", "scenario", "OTHER")));
        assertThrows(NoApplicableStrategyException.class, () -> book.select(Map.of("context", "PL")));
    }

    // ---- a bad book is refused when it is built ----

    @Test
    void strategiesMustTestTheSameAttributes() {
        var onlyScenario = new Strategy("default", new Criteria(Map.of("scenario", "DEFAULT")), letters("E"));

        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of(PL_REPRESENTATION, onlyScenario)));
    }

    @Test
    void twoStrategiesCannotHaveTheSameCriteria() {
        var duplicate = new Strategy("another-pl-rep", criteria("PL", "REPRESENTATION"), letters("F"));

        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of(PL_REPRESENTATION, duplicate)));
    }

    @Test
    void namesMustBeUniqueAndABookCannotBeEmpty() {
        var sameName = new Strategy("pl-default", criteria("CL", "DEFAULT"), letters("G"));

        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of(PL_DEFAULT, sameName)));
        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of()));
    }
}
