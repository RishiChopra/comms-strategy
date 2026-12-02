package com.closepf.comms.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.strategy.Channel;
import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Criteria;
import com.closepf.comms.strategy.Sequence;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StrategyYamlTest {

    private static StrategyBook book(String name, Map<String, String> criteria, Communication... communications) {
        return new StrategyBook(List.of(new Strategy(name, new Criteria(criteria), new Sequence(List.of(communications)))));
    }

    @Test
    void aStrategyIsWrittenInTheShapeTheJobsRead() {
        var yaml = StrategyYaml.of(book("pl-representation", Map.of("scenario", "REPRESENTATION", "context", "PL"),
                new Communication("REP-1", Channel.LETTER, 3, "PL_REP_1"),
                new Communication("REP-2", Channel.EMAIL, 10, "PL_REP_2")));

        assertEquals("""
                communication:
                  strategies:
                    - name: pl-representation
                      criteria:
                        context: PL
                        scenario: REPRESENTATION
                      sequence:
                        - { code: REP-1, channel: LETTER, day: 3, template: PL_REP_1 }
                        - { code: REP-2, channel: EMAIL, day: 10, template: PL_REP_2 }
                """, yaml);
    }

    @Test
    void strategiesAreWrittenInTheOrderOfTheBook() {
        var first = new Strategy("a", new Criteria(Map.of("context", "PL")), new Sequence(List.of(new Communication("A-1", Channel.SMS, 1, "T1"))));
        var second = new Strategy("b", new Criteria(Map.of("context", "CL")), new Sequence(List.of(new Communication("B-1", Channel.LETTER, 2, "T2"))));

        assertEquals("""
                communication:
                  strategies:
                    - name: a
                      criteria:
                        context: PL
                      sequence:
                        - { code: A-1, channel: SMS, day: 1, template: T1 }
                    - name: b
                      criteria:
                        context: CL
                      sequence:
                        - { code: B-1, channel: LETTER, day: 2, template: T2 }
                """, StrategyYaml.of(new StrategyBook(List.of(first, second))));
    }

    @Test
    void textThatYamlWouldReadAsSomethingElseIsQuoted() {
        var yaml = StrategyYaml.of(book("no", Map.of("context", "PL"),
                new Communication("1", Channel.LETTER, 0, "say \"hi\" \\ now"),
                new Communication("2-b", Channel.LETTER, 1, "has space"),
                new Communication("TRUE", Channel.LETTER, 2, "T")));

        assertEquals("""
                communication:
                  strategies:
                    - name: "no"
                      criteria:
                        context: PL
                      sequence:
                        - { code: "1", channel: LETTER, day: 0, template: "say \\"hi\\" \\\\ now" }
                        - { code: "2-b", channel: LETTER, day: 1, template: "has space" }
                        - { code: "TRUE", channel: LETTER, day: 2, template: T }
                """, yaml);
    }
}
