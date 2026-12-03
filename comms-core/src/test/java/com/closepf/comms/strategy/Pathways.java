package com.closepf.comms.strategy;

import static com.closepf.comms.strategy.Channel.EMAIL;
import static com.closepf.comms.strategy.Channel.OUTBOUND_DIAL;
import static com.closepf.comms.strategy.Channel.POSTAL;
import static com.closepf.comms.strategy.Channel.SMS;

import java.util.List;
import java.util.Map;

/**
 * The four missed-payment pathways as the business sheet gives them (days, channels, entry codes, the template
 * ids the sheet shows). Test data shared by the core tests so they run on realistic sequences.
 */
public final class Pathways {

    private Pathways() {
    }

    private static Strategy pathway(String name, String scenario, String customerType, Communication... communications) {
        return new Strategy(name,
                new Criteria(Map.of("context", "PL", "scenario", scenario, "customer-type", customerType)),
                new Sequence(List.of(communications)));
    }

    private static Communication step(String pathway, int number, Channel channel, int day, String template) {
        return new Communication("%s_%02d".formatted(pathway, number), channel, day, template);
    }

    public static final Strategy DIGITAL_REPRESENTATION = pathway("MP_DIGI_REP", "REPRESENTATION", "DIGITAL",
            step("MP_DIGI_REP", 1, EMAIL, 1, "CBP-AR-E-MP"), step("MP_DIGI_REP", 2, SMS, 1, null),
            step("MP_DIGI_REP", 3, EMAIL, 6, "CBP-AR-E-REM1"), step("MP_DIGI_REP", 4, SMS, 6, null),
            step("MP_DIGI_REP", 5, OUTBOUND_DIAL, 8, null), step("MP_DIGI_REP", 6, POSTAL, 11, "CBP-AR-NOD"),
            step("MP_DIGI_REP", 7, EMAIL, 14, "CBP-AR-E-REM2"), step("MP_DIGI_REP", 8, SMS, 14, null),
            step("MP_DIGI_REP", 9, OUTBOUND_DIAL, 17, null), step("MP_DIGI_REP", 10, EMAIL, 21, "CBP-AR-E-REM3"),
            step("MP_DIGI_REP", 11, SMS, 21, null), step("MP_DIGI_REP", 12, SMS, 24, null));

    public static final Strategy DIGITAL_TECHNICAL_DEFAULT = pathway("MP_DIGI_TECD", "TECHNICAL_DEFAULT", "DIGITAL",
            step("MP_DIGI_TECD", 1, EMAIL, 1, "CBP-AR-E-MP_TD"), step("MP_DIGI_TECD", 2, SMS, 1, null),
            step("MP_DIGI_TECD", 3, EMAIL, 5, "CBP-AR-E-REM1"), step("MP_DIGI_TECD", 4, SMS, 5, null),
            step("MP_DIGI_TECD", 5, OUTBOUND_DIAL, 7, null), step("MP_DIGI_TECD", 6, POSTAL, 11, "CBP-AR-NOD"),
            step("MP_DIGI_TECD", 7, EMAIL, 14, "CBP-AR-E-REM2"), step("MP_DIGI_TECD", 8, SMS, 14, null),
            step("MP_DIGI_TECD", 9, OUTBOUND_DIAL, 17, null), step("MP_DIGI_TECD", 10, EMAIL, 21, "CBP-AR-E-REM3"),
            step("MP_DIGI_TECD", 11, SMS, 21, null), step("MP_DIGI_TECD", 12, SMS, 24, null));

    public static final Strategy NON_DIGITAL_REPRESENTATION = pathway("MP_NON_DIGI_REP", "REPRESENTATION", "NON_DIGITAL",
            step("MP_NON_DIGI_REP", 1, POSTAL, 1, "CBP-AR-MP"), step("MP_NON_DIGI_REP", 2, SMS, 1, null),
            step("MP_NON_DIGI_REP", 3, POSTAL, 6, "CBP-AR-REM1"), step("MP_NON_DIGI_REP", 4, SMS, 6, null),
            step("MP_NON_DIGI_REP", 5, OUTBOUND_DIAL, 8, null), step("MP_NON_DIGI_REP", 6, POSTAL, 11, "CBP-AR-NOD"),
            step("MP_NON_DIGI_REP", 7, SMS, 14, null), step("MP_NON_DIGI_REP", 8, OUTBOUND_DIAL, 17, null),
            step("MP_NON_DIGI_REP", 9, POSTAL, 21, "CBP-AR-REM3"), step("MP_NON_DIGI_REP", 10, SMS, 21, null),
            step("MP_NON_DIGI_REP", 11, SMS, 24, null));

    public static final Strategy NON_DIGITAL_TECHNICAL_DEFAULT = pathway("MP_NON_DIGI_TECD", "TECHNICAL_DEFAULT", "NON_DIGITAL",
            step("MP_NON_DIGI_TECD", 1, POSTAL, 1, "TBC_MP_NON_DIGI_TECD_01"), step("MP_NON_DIGI_TECD", 2, SMS, 1, null),
            step("MP_NON_DIGI_TECD", 3, POSTAL, 5, "TBC_MP_NON_DIGI_TECD_03"), step("MP_NON_DIGI_TECD", 4, SMS, 5, null),
            step("MP_NON_DIGI_TECD", 5, OUTBOUND_DIAL, 7, null), step("MP_NON_DIGI_TECD", 6, POSTAL, 11, "TBC_MP_NON_DIGI_TECD_06"),
            step("MP_NON_DIGI_TECD", 7, OUTBOUND_DIAL, 17, null), step("MP_NON_DIGI_TECD", 8, POSTAL, 21, "TBC_MP_NON_DIGI_TECD_08"),
            step("MP_NON_DIGI_TECD", 9, SMS, 21, null), step("MP_NON_DIGI_TECD", 10, SMS, 24, null));

    public static final StrategyBook BOOK = new StrategyBook(List.of(
            DIGITAL_REPRESENTATION, DIGITAL_TECHNICAL_DEFAULT, NON_DIGITAL_REPRESENTATION, NON_DIGITAL_TECHNICAL_DEFAULT));

    /** The attributes a process supplies for a candidate on a pathway. */
    public static Map<String, String> attributes(String scenario, String customerType) {
        return Map.of("context", "PL", "scenario", scenario, "customer-type", customerType);
    }
}
