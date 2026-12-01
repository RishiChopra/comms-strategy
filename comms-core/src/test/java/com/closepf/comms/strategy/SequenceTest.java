package com.closepf.comms.strategy;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SequenceTest {

    private static final Communication DAY_30 = new Communication("SF_30", Channel.LETTER, 30, "shortfall-30");
    private static final Communication DAY_60 = new Communication("SF_60", Channel.LETTER, 60, "shortfall-60");
    private static final Communication DAY_90 = new Communication("SF_90", Channel.LETTER, 90, "shortfall-90");

    @Test
    void eachCommunicationIsDueItsNumberOfDaysAfterTheAnchor() {
        var sequence = new Sequence(List.of(DAY_30, DAY_60, DAY_90));

        var scheduled = sequence.plan(LocalDate.of(2027, 1, 4));

        assertEquals(LocalDate.of(2027, 2, 3), scheduled.get(0).dueDate());
        assertEquals(LocalDate.of(2027, 3, 5), scheduled.get(1).dueDate());
        assertEquals(LocalDate.of(2027, 4, 4), scheduled.get(2).dueDate());
    }

    @Test
    void theDatesFollowTheAnchorNotTheDayTheJobRuns() {
        var sequence = new Sequence(List.of(DAY_30));

        assertEquals(LocalDate.of(2027, 2, 3), sequence.plan(LocalDate.of(2027, 1, 4)).getFirst().dueDate());
        assertEquals(LocalDate.of(2027, 2, 10), sequence.plan(LocalDate.of(2027, 1, 11)).getFirst().dueDate());
    }

    @Test
    void aSequenceCannotBeEmpty() {
        assertThrows(IllegalArgumentException.class, () -> new Sequence(List.of()));
    }

    @Test
    void daysMustIncrease() {
        assertThrows(IllegalArgumentException.class, () -> new Sequence(List.of(DAY_60, DAY_30)));
        assertThrows(IllegalArgumentException.class, () ->
                new Sequence(List.of(DAY_30, new Communication("OTHER", Channel.EMAIL, 30, "t"))));
    }

    @Test
    void codesMustBeUnique() {
        assertThrows(IllegalArgumentException.class, () ->
                new Sequence(List.of(DAY_30, new Communication("SF_30", Channel.LETTER, 60, "t"))));
    }

    @Test
    void aCommunicationNeedsACodeAChannelATemplateAndADayThatIsNotNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Communication("", Channel.LETTER, 1, "t"));
        assertThrows(IllegalArgumentException.class, () -> new Communication("A", null, 1, "t"));
        assertThrows(IllegalArgumentException.class, () -> new Communication("A", Channel.LETTER, -1, "t"));
        assertThrows(IllegalArgumentException.class, () -> new Communication("A", Channel.LETTER, 1, " "));
    }
}
