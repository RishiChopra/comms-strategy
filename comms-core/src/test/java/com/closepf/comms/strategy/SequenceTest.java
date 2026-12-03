package com.closepf.comms.strategy;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SequenceTest {

    private static final Communication MISSED_PAYMENT_LETTER = new Communication("MP_NON_DIGI_REP_01", Channel.POSTAL, 0, "CBP-AR-MP");
    private static final Communication REMINDER_LETTER = new Communication("MP_NON_DIGI_REP_03", Channel.POSTAL, 6, "CBP-AR-REM1");
    private static final Communication NOTICE_OF_DEFAULT = new Communication("MP_NON_DIGI_REP_06", Channel.POSTAL, 11, "CBP-AR-NOD");

    @Test
    void dayZeroIsTheStartDateItselfAndEachLaterDayFollowsFromIt() {
        var sequence = new Sequence(List.of(MISSED_PAYMENT_LETTER, REMINDER_LETTER, NOTICE_OF_DEFAULT));

        var scheduled = sequence.plan(LocalDate.of(2026, 12, 1));

        assertEquals(List.of(
                new ScheduledCommunication(MISSED_PAYMENT_LETTER, LocalDate.of(2026, 12, 1)),
                new ScheduledCommunication(REMINDER_LETTER, LocalDate.of(2026, 12, 7)),
                new ScheduledCommunication(NOTICE_OF_DEFAULT, LocalDate.of(2026, 12, 12))), scheduled);
    }

    @Test
    void theDatesFollowTheStartDateNotTheDayTheJobRuns() {
        var sequence = new Sequence(List.of(REMINDER_LETTER));

        assertEquals(List.of(new ScheduledCommunication(REMINDER_LETTER, LocalDate.of(2026, 12, 8))), sequence.plan(LocalDate.of(2026, 12, 2)));
        assertEquals(List.of(new ScheduledCommunication(REMINDER_LETTER, LocalDate.of(2026, 12, 16))), sequence.plan(LocalDate.of(2026, 12, 10)));
    }

    @Test
    void aSequenceCannotBeEmpty() {
        assertThrows(IllegalArgumentException.class, () -> new Sequence(List.of()));
    }

    @Test
    void daysMustNotGoBack() {
        assertThrows(IllegalArgumentException.class, () -> new Sequence(List.of(NOTICE_OF_DEFAULT, REMINDER_LETTER)));
    }

    @Test
    void severalCommunicationsMayFallOnTheSameDayInTheOrderListed() {
        var email = new Communication("MP_DIGI_REP_01", Channel.EMAIL, 0, "CBP-AR-E-MP");
        var sms = new Communication("MP_DIGI_REP_02", Channel.SMS, 0, null);
        var sequence = new Sequence(List.of(email, sms));

        assertEquals(List.of(
                new ScheduledCommunication(email, LocalDate.of(2026, 12, 1)),
                new ScheduledCommunication(sms, LocalDate.of(2026, 12, 1))), sequence.plan(LocalDate.of(2026, 12, 1)));
    }

    @Test
    void codesMustBeUnique() {
        assertThrows(IllegalArgumentException.class, () -> new Sequence(List.of(MISSED_PAYMENT_LETTER,
                new Communication("MP_NON_DIGI_REP_01", Channel.POSTAL, 6, "CBP-AR-REM1"))));
    }

    @Test
    void aCommunicationNeedsACodeAChannelAndADayThatIsNotNegative() {
        assertThrows(IllegalArgumentException.class, () -> new Communication("", Channel.POSTAL, 1, "CBP-AR-MP"));
        assertThrows(IllegalArgumentException.class, () -> new Communication("MP_NON_DIGI_REP_01", null, 1, "CBP-AR-MP"));
        assertThrows(IllegalArgumentException.class, () -> new Communication("MP_NON_DIGI_REP_01", Channel.POSTAL, -1, "CBP-AR-MP"));
    }

    @Test
    void postalAndEmailNeedATemplate() {
        assertThrows(IllegalArgumentException.class, () -> new Communication("MP_NON_DIGI_REP_01", Channel.POSTAL, 1, " "));
        assertThrows(IllegalArgumentException.class, () -> new Communication("MP_DIGI_REP_01", Channel.EMAIL, 1, null));
    }

    @Test
    void anSmsOrAnOutboundDialNeedsNoTemplateAndHasAnEmptyOne() {
        assertEquals("", new Communication("MP_DIGI_REP_02", Channel.SMS, 0, null).template());
        assertEquals("", new Communication("MP_DIGI_REP_05", Channel.OUTBOUND_DIAL, 8, " ").template());
    }

    @Test
    void theRealPathwaysAreValidSequencesOfTheSizesInTheBusinessSheet() {
        assertEquals(List.of(12, 12, 11, 10), List.of(
                Pathways.DIGITAL_REPRESENTATION.sequence().communications().size(),
                Pathways.DIGITAL_TECHNICAL_DEFAULT.sequence().communications().size(),
                Pathways.NON_DIGITAL_REPRESENTATION.sequence().communications().size(),
                Pathways.NON_DIGITAL_TECHNICAL_DEFAULT.sequence().communications().size()));
    }

    @Test
    void aScheduledCommunicationNeedsACommunicationAndADueDate() {
        var communication = Pathways.NON_DIGITAL_REPRESENTATION.sequence().communications().getFirst();

        assertThrows(IllegalArgumentException.class, () -> new ScheduledCommunication(null, java.time.LocalDate.of(2026, 12, 1)));
        assertThrows(IllegalArgumentException.class, () -> new ScheduledCommunication(communication, null));
    }

    @Test
    void aStrategyNeedsANameCriteriaAndASequence() {
        var strategy = Pathways.NON_DIGITAL_REPRESENTATION;

        assertThrows(IllegalArgumentException.class, () -> new Strategy(" ", strategy.criteria(), strategy.sequence()));
        assertThrows(IllegalArgumentException.class, () -> new Strategy(strategy.name(), null, strategy.sequence()));
        assertThrows(IllegalArgumentException.class, () -> new Strategy(strategy.name(), strategy.criteria(), null));
    }
}
