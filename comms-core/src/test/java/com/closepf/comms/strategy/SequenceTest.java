package com.closepf.comms.strategy;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SequenceTest {

    private static final Communication DAY_30 = new Communication("SF_30", Channel.POSTAL, 30, "shortfall-30");
    private static final Communication DAY_60 = new Communication("SF_60", Channel.POSTAL, 60, "shortfall-60");
    private static final Communication DAY_90 = new Communication("SF_90", Channel.POSTAL, 90, "shortfall-90");

    @Test
    void eachCommunicationIsDueItsNumberOfDaysAfterTheAnchor() {
        var sequence = new Sequence(List.of(DAY_30, DAY_60, DAY_90));

        var scheduled = sequence.plan(LocalDate.of(2027, 1, 4));

        assertEquals(List.of(
                new ScheduledCommunication(DAY_30, LocalDate.of(2027, 2, 3)),
                new ScheduledCommunication(DAY_60, LocalDate.of(2027, 3, 5)),
                new ScheduledCommunication(DAY_90, LocalDate.of(2027, 4, 4))), scheduled);
    }

    @Test
    void theDatesFollowTheAnchorNotTheDayTheJobRuns() {
        var sequence = new Sequence(List.of(DAY_30));

        assertEquals(List.of(new ScheduledCommunication(DAY_30, LocalDate.of(2027, 2, 3))), sequence.plan(LocalDate.of(2027, 1, 4)));
        assertEquals(List.of(new ScheduledCommunication(DAY_30, LocalDate.of(2027, 2, 10))), sequence.plan(LocalDate.of(2027, 1, 11)));
    }

    @Test
    void aSequenceCannotBeEmpty() {
        assertThrows(IllegalArgumentException.class, () -> new Sequence(List.of()));
    }

    @Test
    void daysMustNotGoBack() {
        assertThrows(IllegalArgumentException.class, () -> new Sequence(List.of(DAY_60, DAY_30)));
    }

    @Test
    void severalCommunicationsMayFallOnTheSameDayInTheOrderListed() {
        var email = new Communication("DIGI_01", Channel.EMAIL, 1, "CBP-AR-E-MP");
        var sms = new Communication("DIGI_02", Channel.SMS, 1, null);
        var sequence = new Sequence(List.of(email, sms));

        assertEquals(List.of(
                new ScheduledCommunication(email, LocalDate.of(2026, 12, 2)),
                new ScheduledCommunication(sms, LocalDate.of(2026, 12, 2))), sequence.plan(LocalDate.of(2026, 12, 1)));
    }

    @Test
    void codesMustBeUnique() {
        assertThrows(IllegalArgumentException.class, () ->
                new Sequence(List.of(DAY_30, new Communication("SF_30", Channel.POSTAL, 60, "t"))));
    }

    @Test
    void aCommunicationNeedsACodeAChannelAndADayThatIsNotNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Communication("", Channel.POSTAL, 1, "t"));
        assertThrows(IllegalArgumentException.class, () -> new Communication("A", null, 1, "t"));
        assertThrows(IllegalArgumentException.class, () -> new Communication("A", Channel.POSTAL, -1, "t"));
    }

    @Test
    void postalAndEmailNeedATemplate() {
        assertThrows(IllegalArgumentException.class, () -> new Communication("A", Channel.POSTAL, 1, " "));
        assertThrows(IllegalArgumentException.class, () -> new Communication("A", Channel.EMAIL, 1, null));
    }

    @Test
    void anSmsOrAnOutboundDialNeedsNoTemplateAndHasAnEmptyOne() {
        assertEquals("", new Communication("A", Channel.SMS, 1, null).template());
        assertEquals("", new Communication("B", Channel.OUTBOUND_DIAL, 8, " ").template());
    }
}
