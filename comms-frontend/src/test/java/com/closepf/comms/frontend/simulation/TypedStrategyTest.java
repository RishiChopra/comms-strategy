package com.closepf.comms.frontend.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TypedStrategyTest {

    private static TypedStep step(String code, String channel, String day, String template) {
        return new TypedStep(code, channel, day, template);
    }

    private static TypedStrategy strategy(TypedStep... steps) {
        return new TypedStrategy("MP_NO_DD_MANDATE", "PL", "NO_DD_MANDATE", "DIGITAL", List.of(steps));
    }

    @Test
    void aSoundStrategyHasNoProblemsAndBecomesTheCoreStrategy() {
        var typed = strategy(
                step("MP_NO_DD_MANDATE_01", "EMAIL", "0", "CBP-AR-E-MP"),
                step("MP_NO_DD_MANDATE_02", "SMS", "0", ""),
                step("MP_NO_DD_MANDATE_03", "POSTAL", "6", "CBP-AR-NOD"));

        assertEquals(List.of(), typed.problems());
        assertEquals(new Strategy("MP_NO_DD_MANDATE",
                new Criteria(Map.of("context", "PL", "scenario", "NO_DD_MANDATE", "customer-type", "DIGITAL")),
                new Sequence(List.of(
                        new Communication("MP_NO_DD_MANDATE_01", Channel.EMAIL, 0, "CBP-AR-E-MP"),
                        new Communication("MP_NO_DD_MANDATE_02", Channel.SMS, 0, ""),
                        new Communication("MP_NO_DD_MANDATE_03", Channel.POSTAL, 6, "CBP-AR-NOD")))), typed.toStrategy());
    }

    @Test
    void aCommunicationCanBeAddedAndRemovedWithoutChangingTheStrategyItCameFrom() {
        var one = strategy(step("MP_X_01", "SMS", "0", ""));
        var two = one.withBlankStep();

        assertEquals(List.of(step("MP_X_01", "SMS", "0", ""), TypedStep.blank()), two.getSteps());
        assertEquals(List.of(step("MP_X_01", "SMS", "0", "")), one.getSteps());
        assertEquals(List.of(TypedStep.blank()), two.withoutStep(0).getSteps());
        assertEquals(two.getSteps(), two.withoutStep(5).getSteps());
        assertEquals("MP_NO_DD_MANDATE", two.withoutStep(1).getName());
    }

    @Test
    void onlyAStrategyWithNothingTypedAtAllIsEmpty() {
        assertTrue(TypedStrategy.blank().isEmpty());
        assertTrue(TypedStrategy.blank().withBlankStep().isEmpty());
        assertFalse(new TypedStrategy("", "", "", "", List.of(step("", "", "6", ""))).isEmpty());
        assertFalse(new TypedStrategy("", "", "SOMETHING_NEW", "", List.of(TypedStep.blank())).isEmpty());
    }

    @Test
    void textIsTrimmedAndAChannelMayBeTypedInAnyCase() {
        var typed = new TypedStrategy("  MP_X ", " PL", "NO_DD_MANDATE ", " DIGITAL ",
                List.of(step(" MP_X_01 ", " email ", " 0 ", " CBP-AR-E-MP ")));

        assertEquals(List.of(), typed.problems());
        assertEquals(new Communication("MP_X_01", Channel.EMAIL, 0, "CBP-AR-E-MP"),
                typed.toStrategy().sequence().communications().getFirst());
    }

    @Test
    void aBlankStrategySaysEverythingThatIsMissing() {
        assertEquals(List.of("strategy name is required", "context is required", "scenario is required",
                "customer type is required", "communication 1: code is required",
                "communication 1: channel must be one of [POSTAL, EMAIL, SMS, OUTBOUND_DIAL]",
                "communication 1: day must be a whole number such as 0 or 6"), TypedStrategy.blank().problems());
    }

    @Test
    void aStrategyWithNoCommunicationsIsRefused() {
        assertEquals(List.of("at least one communication is required"),
                new TypedStrategy("MP_X", "PL", "NO_DD_MANDATE", "DIGITAL", List.of()).problems());
    }

    @Test
    void aChannelOrDayThatIsNotOneIsReportedWithItsCommunicationNumber() {
        var typed = strategy(
                step("MP_X_01", "EMAIL", "0", "CBP-AR-E-MP"),
                step("MP_X_02", "FAX", "soon", ""));

        assertEquals(List.of("communication 2: channel must be one of [POSTAL, EMAIL, SMS, OUTBOUND_DIAL]",
                "communication 2: day must be a whole number such as 0 or 6"), typed.problems());
    }

    @Test
    void theCoreRulesOfASequenceAreReportedInTheCoresOwnWords() {
        assertEquals(List.of("Communication MP_X_01 needs a template"),
                strategy(step("MP_X_01", "POSTAL", "0", "")).problems());
        assertEquals(List.of("Communication MP_X_02 must not come on an earlier day than MP_X_01"),
                strategy(step("MP_X_01", "SMS", "6", ""), step("MP_X_02", "SMS", "0", "")).problems());
        assertEquals(List.of("Communication codes must be unique: [MP_X_01, MP_X_01]"),
                strategy(step("MP_X_01", "SMS", "0", ""), step("MP_X_01", "SMS", "6", "")).problems());
        assertEquals(List.of("Communication MP_X_01 must be on day 0 (the anchor date) or later: -1"),
                strategy(step("MP_X_01", "SMS", "-1", "")).problems());
    }
}
