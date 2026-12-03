package com.closepf.comms.strategy;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CriteriaTest {

    private final Criteria digitalRepresentation = Pathways.DIGITAL_REPRESENTATION.criteria();

    @Test
    void aCandidateIsAcceptedWhenItHasEveryKeyWithTheSameValue() {
        assertTrue(digitalRepresentation.accepts(Pathways.attributes("REPRESENTATION", "DIGITAL")));
        assertFalse(digitalRepresentation.accepts(Pathways.attributes("REPRESENTATION", "NON_DIGITAL")));
        assertFalse(digitalRepresentation.accepts(Pathways.attributes("TECHNICAL_DEFAULT", "DIGITAL")));
        assertFalse(digitalRepresentation.accepts(Map.of("context", "CL", "scenario", "REPRESENTATION", "customer-type", "DIGITAL")));
    }

    @Test
    void aMissingAttributeIsNeverAccepted() {
        assertFalse(digitalRepresentation.accepts(Map.of("context", "PL", "scenario", "REPRESENTATION")));
    }

    @Test
    void aCandidateMayCarryExtraAttributes() {
        assertTrue(digitalRepresentation.accepts(
                Map.of("context", "PL", "scenario", "REPRESENTATION", "customer-type", "DIGITAL", "loan-status", "ACTIVE")));
    }

    @Test
    void criteriaWithNoConditionsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Criteria(Map.of()));
        assertThrows(IllegalArgumentException.class, () -> new Criteria(Map.of("context", " ")));
    }
}
