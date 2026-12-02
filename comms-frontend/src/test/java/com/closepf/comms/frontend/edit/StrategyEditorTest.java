package com.closepf.comms.frontend.edit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.frontend.view.Condition;
import com.closepf.comms.frontend.view.TimelineStep;
import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StrategyEditorTest {

    private static final List<Condition> REPRESENTATION = List.of(new Condition("context", "PL"), new Condition("scenario", "REPRESENTATION"));
    private static final List<Condition> NO_MANDATE = List.of(new Condition("context", "PL"), new Condition("scenario", "NO_DD_MANDATE"));

    private static Strategy strategy(String name, String scenario, Communication... communications) {
        return new Strategy(name, new Criteria(Map.of("context", "PL", "scenario", scenario)), new Sequence(List.of(communications)));
    }

    private static Communication letter(String code, int day, String template) {
        return new Communication(code, Channel.LETTER, day, template);
    }

    private static final StrategyBook BOOK = new StrategyBook(List.of(
            strategy("pl-representation", "REPRESENTATION", letter("REP-1", 3, "T1"), letter("REP-2", 10, "T2")),
            strategy("pl-no-dd-mandate", "NO_DD_MANDATE", letter("MAN-1", 2, "T3"))));

    private static StrategyEdits edits(StrategyEdit... strategies) {
        return new StrategyEdits(List.of(strategies));
    }

    private static StrategyEdit steps(StepEdit... steps) {
        return new StrategyEdit(List.of(steps));
    }

    @Test
    void withNoEditsEverythingStaysAsConfiguredAndNothingIsChanged() {
        assertEquals(new EditedStrategies(List.of(
                new EditedStrategy("pl-representation", REPRESENTATION,
                        List.of(new StepRow("REP-1", "LETTER", "3", "T1"), new StepRow("REP-2", "LETTER", "10", "T2")), List.of(),
                        List.of(new TimelineStep("REP-1", Channel.LETTER, 3, "T1", 30), new TimelineStep("REP-2", Channel.LETTER, 10, "T2", 100))),
                new EditedStrategy("pl-no-dd-mandate", NO_MANDATE,
                        List.of(new StepRow("MAN-1", "LETTER", "2", "T3")), List.of(),
                        List.of(new TimelineStep("MAN-1", Channel.LETTER, 2, "T3", 100)))),
                Optional.of(BOOK), false),
                StrategyEditor.apply(BOOK, StrategyEdits.none()));
    }

    @Test
    void validEditsBecomeTheStrategiesTheSimulationShouldUse() {
        var result = StrategyEditor.apply(BOOK, edits(
                steps(new StepEdit("LETTER", "5", "T1"), new StepEdit("EMAIL", "20", "T2-NEW"))));

        var expectedBook = new StrategyBook(List.of(
                new Strategy("pl-representation", new Criteria(Map.of("context", "PL", "scenario", "REPRESENTATION")),
                        new Sequence(List.of(letter("REP-1", 5, "T1"), new Communication("REP-2", Channel.EMAIL, 20, "T2-NEW")))),
                BOOK.strategies().get(1)));
        assertEquals(new EditedStrategies(List.of(
                new EditedStrategy("pl-representation", REPRESENTATION,
                        List.of(new StepRow("REP-1", "LETTER", "5", "T1"), new StepRow("REP-2", "EMAIL", "20", "T2-NEW")), List.of(),
                        List.of(new TimelineStep("REP-1", Channel.LETTER, 5, "T1", 25), new TimelineStep("REP-2", Channel.EMAIL, 20, "T2-NEW", 100))),
                new EditedStrategy("pl-no-dd-mandate", NO_MANDATE,
                        List.of(new StepRow("MAN-1", "LETTER", "2", "T3")), List.of(),
                        List.of(new TimelineStep("MAN-1", Channel.LETTER, 2, "T3", 100)))),
                Optional.of(expectedBook), true), result);
    }

    @Test
    void aDayThatIsNotAWholeNumberIsReportedAndThereIsNoTimelineOrBook() {
        var result = StrategyEditor.apply(BOOK, edits(steps(new StepEdit("LETTER", "soon", "T1"), new StepEdit("LETTER", "10", "T2"))));

        assertEquals(new EditedStrategy("pl-representation", REPRESENTATION,
                List.of(new StepRow("REP-1", "LETTER", "soon", "T1"), new StepRow("REP-2", "LETTER", "10", "T2")),
                List.of("Communication REP-1 needs its day as a whole number"), List.of()), result.strategies().getFirst());
        assertEquals(Optional.empty(), result.book());
        assertEquals(true, result.changed());
        assertEquals(List.of("pl-representation: Communication REP-1 needs its day as a whole number"), result.problems());
    }

    @Test
    void theCoreRulesAreTheOnesThatSpeak() {
        var laterNotEarlier = StrategyEditor.apply(BOOK, edits(steps(new StepEdit("LETTER", "10", "T1"), new StepEdit("LETTER", "10", "T2"))));
        var noTemplate = StrategyEditor.apply(BOOK, edits(steps(new StepEdit("LETTER", "3", ""), new StepEdit("LETTER", "10", "T2"))));
        var negative = StrategyEditor.apply(BOOK, edits(steps(new StepEdit("LETTER", "-1", "T1"), new StepEdit("LETTER", "10", "T2"))));

        assertEquals(List.of("pl-representation: Communication REP-2 must come on a later day than REP-1"), laterNotEarlier.problems());
        assertEquals(List.of("pl-representation: Communication REP-1 needs a template"), noTemplate.problems());
        assertEquals(List.of("pl-representation: Communication REP-1 has a negative day: -1"), negative.problems());
    }

    @Test
    void anUnknownChannelIsReported() {
        var result = StrategyEditor.apply(BOOK, edits(steps(new StepEdit("PIGEON", "3", "T1"), new StepEdit("LETTER", "10", "T2"))));

        assertEquals(List.of("pl-representation: Communication REP-1 has an unknown channel: 'PIGEON'"), result.problems());
    }

    @Test
    void aProblemInOneStrategyLeavesTheOtherUntouchedAndStillShown() {
        var result = StrategyEditor.apply(BOOK, edits(steps(new StepEdit("LETTER", "x", "T1")), steps(new StepEdit("SMS", "4", "T3"))));

        assertEquals(List.of("pl-representation: Communication REP-1 needs its day as a whole number"), result.problems());
        assertEquals(new EditedStrategy("pl-no-dd-mandate", NO_MANDATE, List.of(new StepRow("MAN-1", "SMS", "4", "T3")), List.of(),
                List.of(new TimelineStep("MAN-1", Channel.SMS, 4, "T3", 100))), result.strategies().get(1));
    }

    @Test
    void aCommunicationWithNoTypedValuesKeepsItsConfiguredOnes() {
        var result = StrategyEditor.apply(BOOK, edits(steps(new StepEdit("LETTER", "4", "T1"))));

        assertEquals(List.of(new StepRow("REP-1", "LETTER", "4", "T1"), new StepRow("REP-2", "LETTER", "10", "T2")),
                result.strategies().getFirst().rows());
    }

    @Test
    void typingTheConfiguredValuesAgainIsNotAChange() {
        var result = StrategyEditor.apply(BOOK, edits(steps(new StepEdit("LETTER", "3", "T1"), new StepEdit("LETTER", "10", "T2"))));

        assertEquals(false, result.changed());
    }
}
