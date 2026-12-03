package com.closepf.comms.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class YamlKeysTest {

    @Test
    void everyKeyTheRealYamlUsesIsKnown() {
        assertEquals(List.of(), YamlKeys.unknown(List.of(
                "communication.strategies[0].name",
                "communication.strategies[0].criteria.context",
                "communication.strategies[0].criteria.customer-type",
                "communication.strategies[3].sequence[11].code",
                "communication.strategies[3].sequence[11].channel",
                "communication.strategies[3].sequence[11].day",
                "communication.strategies[3].sequence[11].template")));
    }

    @Test
    void keysOutsideTheCommunicationSectionAreNotOurBusiness() {
        assertEquals(List.of(), YamlKeys.unknown(List.of("frontend.notice", "spring.config.import", "communications.other")));
    }

    @Test
    void aMisspeltKeyAnywhereInTheSectionIsReportedInOrder() {
        assertEquals(List.of(
                        "communication.strategies[0].sequence[2].chanel",
                        "communication.strategies[1].sequence[0].temlate",
                        "communication.strategys[0].name"),
                YamlKeys.unknown(List.of(
                        "communication.strategies[1].sequence[0].temlate",
                        "communication.strategies[0].sequence[2].chanel",
                        "communication.strategys[0].name",
                        "communication.strategies[0].name")));
    }
}
