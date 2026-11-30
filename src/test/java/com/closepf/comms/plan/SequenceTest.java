package com.closepf.comms.plan;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SequenceTest {

    private static final Step DAY_30 = new Step("SF_30", Channel.LETTER, 30, "shortfall-30");
    private static final Step DAY_60 = new Step("SF_60", Channel.LETTER, 60, "shortfall-60");
    private static final Step DAY_90 = new Step("SF_90", Channel.LETTER, 90, "shortfall-90");

    @Test
    void eachStepIsDueItsNumberOfDaysAfterTheAnchor() {
        var sequence = new Sequence(List.of(DAY_30, DAY_60, DAY_90));

        var planned = sequence.plan(LocalDate.of(2027, 1, 4));

        assertEquals(LocalDate.of(2027, 2, 3), planned.get(0).dueDate());
        assertEquals(LocalDate.of(2027, 3, 5), planned.get(1).dueDate());
        assertEquals(LocalDate.of(2027, 4, 4), planned.get(2).dueDate());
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
                new Sequence(List.of(DAY_30, new Step("OTHER", Channel.EMAIL, 30, "t"))));
    }

    @Test
    void codesMustBeUnique() {
        assertThrows(IllegalArgumentException.class, () ->
                new Sequence(List.of(DAY_30, new Step("SF_30", Channel.LETTER, 60, "t"))));
    }

    @Test
    void aStepNeedsACodeAChannelATemplateAndADayThatIsNotNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Step("", Channel.LETTER, 1, "t"));
        assertThrows(IllegalArgumentException.class, () -> new Step("A", null, 1, "t"));
        assertThrows(IllegalArgumentException.class, () -> new Step("A", Channel.LETTER, -1, "t"));
        assertThrows(IllegalArgumentException.class, () -> new Step("A", Channel.LETTER, 1, " "));
    }
}
