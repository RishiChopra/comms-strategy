package com.closepf.comms.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.Strategy;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Converting configuration as written into the core classes, using the real missed-payment pathways. */
class StrategyBooksTest {

    private static final Strategy DIGITAL_REPRESENTATION = Pathways.DIGITAL_REPRESENTATION;
    private static final Map<String, String> CRITERIA = DIGITAL_REPRESENTATION.criteria().conditions();

    /** A strategy written back as configuration would write it: no template for an SMS or an outbound dial. */
    private static StrategyProperties propertiesOf(Strategy strategy) {
        return new StrategyProperties(strategy.name(), strategy.criteria().conditions(),
                strategy.sequence().communications().stream()
                        .map(c -> new CommunicationProperties(c.code(), c.channel(), c.day(), c.template().isEmpty() ? null : c.template()))
                        .toList());
    }

    private static CommunicationProperties email(String code, Integer day, String template) {
        return new CommunicationProperties(code, Channel.EMAIL, day, template);
    }

    private static StrategyProperties strategy(String name, Map<String, String> criteria, CommunicationProperties... communications) {
        return new StrategyProperties(name, criteria, Arrays.asList(communications));
    }

    @Test
    void everyRealPathwayWrittenAsPropertiesComesBackAsTheSameStrategy() {
        var book = StrategyBooks.from(Pathways.BOOK.strategies().stream().map(StrategyBooksTest::propertiesOf).toList());

        assertEquals(Pathways.BOOK, book);
    }

    @Test
    void theBookSelectsByAttributes() {
        var book = StrategyBooks.from(List.of(propertiesOf(Pathways.NON_DIGITAL_REPRESENTATION), propertiesOf(DIGITAL_REPRESENTATION)));

        assertEquals(DIGITAL_REPRESENTATION, book.select(Pathways.attributes("REPRESENTATION", "DIGITAL")));
    }

    @Test
    void aCommunicationWithoutATemplateIsAcceptedForAnSmsAndRefusedForAnEmail() {
        var sms = new CommunicationProperties("MP_DIGI_REP_02", Channel.SMS, 1, null);
        var withoutTemplate = email("MP_DIGI_REP_01", 1, null);

        var book = StrategyBooks.from(List.of(strategy("MP_DIGI_REP", CRITERIA, sms)));
        var e = assertThrows(IllegalArgumentException.class,
                () -> StrategyBooks.from(List.of(strategy("MP_DIGI_REP", CRITERIA, withoutTemplate))));

        assertEquals(Channel.SMS, book.strategies().getFirst().sequence().communications().getFirst().channel());
        assertEquals("Strategy 'MP_DIGI_REP': Communication MP_DIGI_REP_01 needs a template", e.getMessage());
    }

    @Test
    void aMissingDayIsReportedRatherThanReadAsADay() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> StrategyBooks.from(List.of(strategy("MP_DIGI_REP", CRITERIA, email("MP_DIGI_REP_01", null, "CBP-AR-E-MP")))));

        assertEquals("Strategy 'MP_DIGI_REP': Communication MP_DIGI_REP_01 needs a day", e.getMessage());
    }

    @Test
    void aStrategyWithoutCommunicationsNamesTheStrategy() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> StrategyBooks.from(List.of(new StrategyProperties("MP_DIGI_REP", CRITERIA, null))));

        assertEquals("Strategy 'MP_DIGI_REP': A sequence needs at least one communication", e.getMessage());
    }

    @Test
    void aStrategyWithoutCriteriaNamesTheStrategy() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> StrategyBooks.from(List.of(strategy("MP_DIGI_REP", null, email("MP_DIGI_REP_01", 1, "CBP-AR-E-MP")))));

        assertEquals("Strategy 'MP_DIGI_REP': Criteria need at least one condition", e.getMessage());
    }

    @Test
    void anEmptyEntryInTheSequenceNamesTheStrategy() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> StrategyBooks.from(List.of(strategy("MP_DIGI_REP", CRITERIA, email("MP_DIGI_REP_01", 1, "CBP-AR-E-MP"), null))));

        assertEquals("Strategy 'MP_DIGI_REP': An entry in the sequence is empty", e.getMessage());
    }

    @Test
    void anEmptyEntryAmongTheStrategiesIsRefused() {
        var e = assertThrows(IllegalArgumentException.class,
                () -> StrategyBooks.from(Arrays.asList(propertiesOf(DIGITAL_REPRESENTATION), null)));

        assertEquals("An entry under communication.strategies is empty", e.getMessage());
    }

    @Test
    void noStrategiesAtAllIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> StrategyBooks.from(null));
        assertThrows(IllegalArgumentException.class, () -> StrategyBooks.from(List.of()));
    }
}
