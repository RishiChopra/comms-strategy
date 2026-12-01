package com.closepf.comms.plan;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StrategyBookTest {

    private static Sequence letters(String code) {
        return new Sequence(List.of(new Communication(code, Channel.LETTER, 5, "t")));
    }

    private static Match match(String context, String scenario) {
        return new Match(Map.of("context", context, "scenario", scenario));
    }

    private static final Strategy PL_REPRESENTATION = new Strategy("pl-representation", match("PL", "REPRESENTATION"), letters("A"));
    private static final Strategy CL_REPRESENTATION = new Strategy("cl-representation", match("CL", "REPRESENTATION"), letters("B"));
    private static final Strategy PL_DEFAULT = new Strategy("pl-default", match("PL", "DEFAULT"), letters("C"));
    private static final Strategy CL_DEFAULT = new Strategy("cl-default", match("CL", "DEFAULT"), letters("D"));

    private final StrategyBook book = new StrategyBook(List.of(PL_REPRESENTATION, CL_REPRESENTATION, PL_DEFAULT, CL_DEFAULT));

    // ---- Match ----

    @Test
    void aCandidateFitsWhenItHasEveryKeyWithTheSameValue() {
        var match = match("PL", "REPRESENTATION");

        assertTrue(match.fits(Map.of("context", "PL", "scenario", "REPRESENTATION")));
        assertFalse(match.fits(Map.of("context", "CL", "scenario", "REPRESENTATION")));
        assertFalse(match.fits(Map.of("context", "PL")), "a missing attribute never fits");
    }

    @Test
    void aCandidateMayCarryExtraAttributes() {
        assertTrue(match("PL", "REPRESENTATION").fits(Map.of("context", "PL", "scenario", "REPRESENTATION", "loan", "L1")));
    }

    @Test
    void aMatchWithNoConditionsIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Match(Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new Match(Map.of("context", " ")));
    }

    // ---- selection ----

    @Test
    void eachCandidateGetsTheStrategyItFits() {
        assertEquals("pl-representation", book.select(Map.of("context", "PL", "scenario", "REPRESENTATION")).name());
        assertEquals("cl-default", book.select(Map.of("context", "CL", "scenario", "DEFAULT")).name());
    }

    @Test
    void aCandidateThatFitsNothingIsRefused() {
        assertThrows(NoMatchingStrategyException.class, () -> book.select(Map.of("context", "PL", "scenario", "OTHER")));
        assertThrows(NoMatchingStrategyException.class, () -> book.select(Map.of("context", "PL")));
    }

    // ---- a bad book is refused when it is built ----

    @Test
    void strategiesMustTestTheSameAttributes() {
        var onlyScenario = new Strategy("default", new Match(Map.of("scenario", "DEFAULT")), letters("E"));

        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of(PL_REPRESENTATION, onlyScenario)));
    }

    @Test
    void twoStrategiesCannotTestTheSameValues() {
        var duplicate = new Strategy("another-pl-rep", match("PL", "REPRESENTATION"), letters("F"));

        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of(PL_REPRESENTATION, duplicate)));
    }

    @Test
    void namesMustBeUniqueAndABookCannotBeEmpty() {
        var sameName = new Strategy("pl-default", match("CL", "DEFAULT"), letters("G"));

        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of(PL_DEFAULT, sameName)));
        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of()));
    }
}
