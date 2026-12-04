package com.closepf.comms.arrears.eligibility.pl;

import com.closepf.comms.arrears.eligibility.ArrearsContext;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class PlConfiguration {

    /** Supplies no candidates until the PL queries are added; no rules yet. */
    @Bean
    ArrearsContext plContext() {
        return new ArrearsContext("PL", Stream::empty, List.of());
    }
}
