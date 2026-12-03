package com.closepf.comms.strategy;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CriteriaTest {

    private final Criteria plRepresentation = new Criteria(Map.of("context", "PL", "scenario", "REPRESENTATION"));

    @Test
    void aCandidateMeetsTheCriteriaWhenItHasEveryKeyWithTheSameValue() {
        assertTrue(plRepresentation.accepts(Map.of("context", "PL", "scenario", "REPRESENTATION")));
        assertFalse(plRepresentation.accepts(Map.of("context", "CL", "scenario", "REPRESENTATION")));
    }

    @Test
    void aMissingAttributeNeverMeetsTheCriteria() {
        assertFalse(plRepresentation.accepts(Map.of("context", "PL")));
    }

    @Test
    void aCandidateMayCarryExtraAttributes() {
        assertTrue(plRepresentation.accepts(Map.of("context", "PL", "scenario", "REPRESENTATION", "loan", "L1")));
    }

    @Test
    void criteriaWithNoConditionsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Criteria(Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new Criteria(Map.of("context", " ")));
    }
}
