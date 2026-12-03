package com.closepf.comms.strategy;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StrategyBookTest {

    private final StrategyBook book = Pathways.BOOK;

    // ---- selection ----

    @Test
    void eachCandidateGetsTheStrategyWhoseCriteriaItMeets() {
        assertEquals(Pathways.DIGITAL_REPRESENTATION, book.select(Pathways.attributes("REPRESENTATION", "DIGITAL")));
        assertEquals(Pathways.DIGITAL_TECHNICAL_DEFAULT, book.select(Pathways.attributes("TECHNICAL_DEFAULT", "DIGITAL")));
        assertEquals(Pathways.NON_DIGITAL_REPRESENTATION, book.select(Pathways.attributes("REPRESENTATION", "NON_DIGITAL")));
        assertEquals(Pathways.NON_DIGITAL_TECHNICAL_DEFAULT, book.select(Pathways.attributes("TECHNICAL_DEFAULT", "NON_DIGITAL")));
    }

    @Test
    void aCandidateThatMeetsNoCriteriaIsRefused() {
        assertThrows(NoApplicableStrategyException.class, () -> book.select(Pathways.attributes("NO_DD_MANDATE", "DIGITAL")));
        assertThrows(NoApplicableStrategyException.class,
                () -> book.select(Map.of("context", "CL", "scenario", "REPRESENTATION", "customer-type", "DIGITAL")));
        assertThrows(NoApplicableStrategyException.class, () -> book.select(Map.of("context", "PL", "scenario", "REPRESENTATION")));
    }

    // ---- a bad book is refused when it is built ----

    @Test
    void strategiesMustTestTheSameAttributes() {
        var withoutCustomerType = new Strategy("MP_REP", new Criteria(Map.of("context", "PL", "scenario", "REPRESENTATION")),
                Pathways.DIGITAL_REPRESENTATION.sequence());

        assertThrows(IllegalArgumentException.class,
                () -> new StrategyBook(List.of(Pathways.DIGITAL_TECHNICAL_DEFAULT, withoutCustomerType)));
    }

    @Test
    void twoStrategiesCannotHaveTheSameCriteria() {
        var duplicate = new Strategy("MP_DIGI_REP_COPY", Pathways.DIGITAL_REPRESENTATION.criteria(),
                Pathways.NON_DIGITAL_REPRESENTATION.sequence());

        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of(Pathways.DIGITAL_REPRESENTATION, duplicate)));
    }

    @Test
    void namesMustBeUniqueAndABookCannotBeEmpty() {
        var sameName = new Strategy("MP_DIGI_REP", Pathways.NON_DIGITAL_REPRESENTATION.criteria(),
                Pathways.NON_DIGITAL_REPRESENTATION.sequence());

        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of(Pathways.DIGITAL_REPRESENTATION, sameName)));
        assertThrows(IllegalArgumentException.class, () -> new StrategyBook(List.of()));
    }
}
