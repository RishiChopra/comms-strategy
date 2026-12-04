package com.closepf.comms.frontend.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StrategiesToTryTest {

    private static final Strategy NO_DD_MANDATE = new Strategy("MP_NO_DD_MANDATE",
            new Criteria(Map.of("context", "PL", "scenario", "NO_DD_MANDATE", "customer-type", "DIGITAL")),
            new Sequence(List.of(new Communication("MP_NO_DD_MANDATE_01", Channel.EMAIL, 0, "CBP-AR-E-MP"))));

    private static TypedStrategy typed(String name, String scenario) {
        return new TypedStrategy(name, "PL", scenario, "DIGITAL",
                List.of(new TypedStep("MP_NO_DD_MANDATE_01", "EMAIL", "0", "CBP-AR-E-MP")));
    }

    @Test
    void withNothingTypedTheConfiguredStrategiesAreUsedAsTheyAre() {
        var toTry = new StrategiesToTry(Pathways.BOOK, TypedStrategy.blank());

        assertEquals(List.of(), toTry.problems());
        assertEquals(Optional.empty(), toTry.trialStrategy());
        assertEquals(Pathways.BOOK, toTry.book());
    }

    @Test
    void aSoundTrialStrategyJoinsTheConfiguredOnesForThatRunOnly() {
        var toTry = new StrategiesToTry(Pathways.BOOK, typed("MP_NO_DD_MANDATE", "NO_DD_MANDATE"));

        List<Strategy> expected = new ArrayList<>(Pathways.BOOK.strategies());
        expected.add(NO_DD_MANDATE);
        assertEquals(List.of(), toTry.problems());
        assertEquals(Optional.of(NO_DD_MANDATE), toTry.trialStrategy());
        assertEquals(expected, toTry.book().strategies());
        assertEquals(4, Pathways.BOOK.strategies().size());
    }

    @Test
    void aStrategyThatIsNotSoundByItselfIsReportedAndNotUsed() {
        var toTry = new StrategiesToTry(Pathways.BOOK, new TypedStrategy("", "", "NO_DD_MANDATE", "", List.of()));

        assertEquals(List.of("strategy name is required", "context is required", "customer type is required",
                "at least one communication is required"), toTry.problems());
        assertEquals(Optional.empty(), toTry.trialStrategy());
    }

    @Test
    void aNameOrCriteriaAConfiguredStrategyAlreadyHasIsReportedInTheCoresWords() {
        assertEquals(List.of("Strategy names must be unique: [MP_DIGI_REP, MP_DIGI_TECD, MP_NON_DIGI_REP, MP_NON_DIGI_TECD, MP_DIGI_REP]"),
                new StrategiesToTry(Pathways.BOOK, typed("MP_DIGI_REP", "NO_DD_MANDATE")).problems());
        assertEquals(List.of("Two strategies have the same criteria"),
                new StrategiesToTry(Pathways.BOOK, typed("MP_COPY", "REPRESENTATION")).problems());
    }
}
