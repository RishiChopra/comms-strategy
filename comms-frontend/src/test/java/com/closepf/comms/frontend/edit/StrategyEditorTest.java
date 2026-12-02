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

    private static StepEdit rep1(String channel, String day, String template) {
        return new StepEdit("REP-1", channel, day, template);
    }

    private static StepEdit rep2(String channel, String day, String template) {
        return new StepEdit("REP-2", channel, day, template);
    }

    private static List<String> codesOf(EditedStrategies result, int strategy) {
        return result.strategies().get(strategy).rows().stream().map(StepRow::code).toList();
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
        var result = StrategyEditor.apply(BOOK, edits(steps(rep1("LETTER", "5", "T1"), rep2("EMAIL", "20", "T2-NEW"))));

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
        var result = StrategyEditor.apply(BOOK, edits(steps(rep1("LETTER", "soon", "T1"), rep2("LETTER", "10", "T2"))));

        assertEquals(new EditedStrategy("pl-representation", REPRESENTATION,
                List.of(new StepRow("REP-1", "LETTER", "soon", "T1"), new StepRow("REP-2", "LETTER", "10", "T2")),
                List.of("Communication REP-1 needs its day as a whole number"), List.of()), result.strategies().getFirst());
        assertEquals(Optional.empty(), result.book());
        assertEquals(true, result.changed());
        assertEquals(List.of("pl-representation: Communication REP-1 needs its day as a whole number"), result.problems());
    }

    @Test
    void theCoreRulesAreTheOnesThatSpeak() {
        var laterNotEarlier = StrategyEditor.apply(BOOK, edits(steps(rep1("LETTER", "10", "T1"), rep2("LETTER", "10", "T2"))));
        var noTemplate = StrategyEditor.apply(BOOK, edits(steps(rep1("LETTER", "3", ""), rep2("LETTER", "10", "T2"))));
        var negative = StrategyEditor.apply(BOOK, edits(steps(rep1("LETTER", "-1", "T1"), rep2("LETTER", "10", "T2"))));
        var sameCode = StrategyEditor.apply(BOOK, edits(steps(rep1("LETTER", "3", "T1"), new StepEdit("REP-1", "LETTER", "10", "T2"))));

        assertEquals(List.of("pl-representation: Communication REP-2 must come on a later day than REP-1"), laterNotEarlier.problems());
        assertEquals(List.of("pl-representation: Communication REP-1 needs a template"), noTemplate.problems());
        assertEquals(List.of("pl-representation: Communication REP-1 has a negative day: -1"), negative.problems());
        assertEquals(List.of("pl-representation: Communication codes must be unique: [REP-1, REP-1]"), sameCode.problems());
    }

    @Test
    void anUnknownChannelIsReported() {
        var result = StrategyEditor.apply(BOOK, edits(steps(rep1("PIGEON", "3", "T1"), rep2("LETTER", "10", "T2"))));

        assertEquals(List.of("pl-representation: Communication REP-1 has an unknown channel: 'PIGEON'"), result.problems());
    }

    @Test
    void aProblemInOneStrategyLeavesTheOtherUntouchedAndStillShown() {
        var result = StrategyEditor.apply(BOOK, edits(steps(rep1("LETTER", "x", "T1"), rep2("LETTER", "10", "T2")),
                steps(new StepEdit("MAN-1", "SMS", "4", "T3"))));

        assertEquals(List.of("pl-representation: Communication REP-1 needs its day as a whole number"), result.problems());
        assertEquals(new EditedStrategy("pl-no-dd-mandate", NO_MANDATE, List.of(new StepRow("MAN-1", "SMS", "4", "T3")), List.of(),
                List.of(new TimelineStep("MAN-1", Channel.SMS, 4, "T3", 100))), result.strategies().get(1));
    }

    @Test
    void aStrategyWithNothingTypedKeepsItsConfiguredCommunications() {
        var result = StrategyEditor.apply(BOOK, edits(steps(rep1("LETTER", "4", "T1"), rep2("LETTER", "10", "T2"))));

        assertEquals(List.of(new StepRow("MAN-1", "LETTER", "2", "T3")), result.strategies().get(1).rows());
    }

    @Test
    void typingTheConfiguredValuesAgainIsNotAChange() {
        var result = StrategyEditor.apply(BOOK, edits(steps(rep1("LETTER", "3", "T1"), rep2("LETTER", "10", "T2"))));

        assertEquals(false, result.changed());
    }

    @Test
    void addingACommunicationContinuesTheSeriesAndKeepsWhatWasTypedSoFar() {
        var typed = edits(steps(rep1("LETTER", "4", "T1"), rep2("EMAIL", "12", "PL_REP_2")));

        var result = StrategyEditor.apply(BOOK, StrategyEditor.addCommunication(BOOK, typed, 0));

        assertEquals(List.of(new StepRow("REP-1", "LETTER", "4", "T1"), new StepRow("REP-2", "EMAIL", "12", "PL_REP_2"),
                new StepRow("REP-3", "EMAIL", "19", "PL_REP_3")), result.strategies().getFirst().rows());
        assertEquals(List.of(), result.problems());
        assertEquals(true, result.changed());
        assertEquals(List.of(new Communication("REP-1", Channel.LETTER, 4, "T1"), new Communication("REP-2", Channel.EMAIL, 12, "PL_REP_2"),
                new Communication("REP-3", Channel.EMAIL, 19, "PL_REP_3")),
                result.book().orElseThrow().strategies().getFirst().sequence().communications());
        assertEquals(List.of(new TimelineStep("REP-1", Channel.LETTER, 4, "T1", 21), new TimelineStep("REP-2", Channel.EMAIL, 12, "PL_REP_2", 63),
                new TimelineStep("REP-3", Channel.EMAIL, 19, "PL_REP_3", 100)), result.strategies().getFirst().timeline());
    }

    @Test
    void addingToTheConfiguredStrategiesLeavesTheOthersAsTheyWere() {
        var result = StrategyEditor.apply(BOOK, StrategyEditor.addCommunication(BOOK, StrategyEdits.none(), 0));

        assertEquals(List.of(new StepRow("REP-1", "LETTER", "3", "T1"), new StepRow("REP-2", "LETTER", "10", "T2"),
                new StepRow("REP-3", "LETTER", "17", "T3")), result.strategies().getFirst().rows());
        assertEquals(StrategyEditor.apply(BOOK, StrategyEdits.none()).strategies().get(1), result.strategies().get(1));
    }

    @Test
    void addingAgainContinuesFromTheOneAdded() {
        var once = StrategyEditor.addCommunication(BOOK, StrategyEdits.none(), 1);
        var twice = StrategyEditor.addCommunication(BOOK, once, 1);

        assertEquals(List.of(new StepRow("MAN-1", "LETTER", "2", "T3"), new StepRow("MAN-2", "LETTER", "9", "T4"),
                new StepRow("MAN-3", "LETTER", "16", "T5")), StrategyEditor.apply(BOOK, twice).strategies().get(1).rows());
    }

    @Test
    void whenTheLastDayIsNotANumberTheNewDayIsLeftForThePresenterToFill() {
        var typed = edits(steps(rep1("LETTER", "3", "T1"), rep2("LETTER", "soon", "T2")));

        var result = StrategyEditor.apply(BOOK, StrategyEditor.addCommunication(BOOK, typed, 0));

        assertEquals(new StepRow("REP-3", "LETTER", "", "T3"), result.strategies().getFirst().rows().getLast());
    }

    @Test
    void aCodeAlreadyTakenIsSkipped() {
        var typed = edits(steps(rep1("LETTER", "3", "T1"), rep2("LETTER", "10", "T2"), new StepEdit("REP-4", "LETTER", "17", "T3")));

        assertEquals(List.of("REP-1", "REP-2", "REP-4", "REP-5"),
                codesOf(StrategyEditor.apply(BOOK, StrategyEditor.addCommunication(BOOK, typed, 0)), 0));
    }

    @Test
    void aPositionThatDoesNotExistChangesNothingWhenAdding() {
        var typed = edits(steps(rep1("LETTER", "4", "T1")));

        assertEquals(typed, StrategyEditor.addCommunication(BOOK, typed, 2));
        assertEquals(typed, StrategyEditor.addCommunication(BOOK, typed, -1));
    }

    @Test
    void removingACommunicationLeavesTheOthersWithTheirCodesAndTheTimelineRedrawn() {
        var result = StrategyEditor.apply(BOOK, StrategyEditor.removeCommunication(BOOK, StrategyEdits.none(), 0, 0));

        assertEquals(new EditedStrategy("pl-representation", REPRESENTATION, List.of(new StepRow("REP-2", "LETTER", "10", "T2")), List.of(),
                List.of(new TimelineStep("REP-2", Channel.LETTER, 10, "T2", 100))), result.strategies().getFirst());
        assertEquals(true, result.changed());
        assertEquals(List.of(new Communication("REP-2", Channel.LETTER, 10, "T2")),
                result.book().orElseThrow().strategies().getFirst().sequence().communications());
    }

    @Test
    void removingFromTheMiddleKeepsWhatWasTypedInTheRest() {
        var three = StrategyEditor.addCommunication(BOOK, edits(steps(rep1("EMAIL", "4", "T1"), rep2("LETTER", "10", "T2"))), 0);

        var result = StrategyEditor.apply(BOOK, StrategyEditor.removeCommunication(BOOK, three, 0, 1));

        assertEquals(List.of(new StepRow("REP-1", "EMAIL", "4", "T1"), new StepRow("REP-3", "LETTER", "17", "T3")),
                result.strategies().getFirst().rows());
        assertEquals(List.of(), result.problems());
    }

    @Test
    void theLastCommunicationOfAStrategyCannotBeRemoved() {
        var result = StrategyEditor.apply(BOOK, StrategyEditor.removeCommunication(BOOK, StrategyEdits.none(), 1, 0));

        assertEquals(StrategyEditor.apply(BOOK, StrategyEdits.none()), result);
    }

    @Test
    void aPositionThatDoesNotExistChangesNothingWhenRemoving() {
        var typed = edits(steps(rep1("LETTER", "4", "T1"), rep2("LETTER", "10", "T2")));

        assertEquals(typed, StrategyEditor.removeCommunication(BOOK, typed, 5, 0));
        assertEquals(StrategyEditor.apply(BOOK, typed), StrategyEditor.apply(BOOK, StrategyEditor.removeCommunication(BOOK, typed, 0, 7)));
        assertEquals(StrategyEditor.apply(BOOK, typed), StrategyEditor.apply(BOOK, StrategyEditor.removeCommunication(BOOK, typed, 0, -1)));
    }

    @Test
    void addingAfterARemovalContinuesFromTheLastCodeLeft() {
        var removed = StrategyEditor.removeCommunication(BOOK, StrategyEdits.none(), 0, 1);

        assertEquals(List.of("REP-1", "REP-2"), codesOf(StrategyEditor.apply(BOOK, StrategyEditor.addCommunication(BOOK, removed, 0)), 0));
    }
}
