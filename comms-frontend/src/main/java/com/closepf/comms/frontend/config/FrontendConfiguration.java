package com.closepf.comms.frontend.config;

import com.closepf.comms.frontend.simulation.PaidOffLoanRule;
import com.closepf.comms.frontend.simulation.Simulation;
import java.time.Clock;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class FrontendConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }

    /** A stand-in rule until the real rules exist. The strategies come with each run. */
    @Bean
    Simulation simulation() {
        return new Simulation(List.of(new PaidOffLoanRule()));
    }
}
