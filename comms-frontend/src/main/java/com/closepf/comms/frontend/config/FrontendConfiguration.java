package com.closepf.comms.frontend.config;

import com.closepf.comms.frontend.simulation.PaidOffLoanRule;
import com.closepf.comms.frontend.simulation.Simulation;
import com.closepf.comms.strategy.StrategyBook;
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

    /** Uses the same strategy book as the batch jobs, and a stand-in rule until the real rules exist. */
    @Bean
    Simulation simulation(StrategyBook book) {
        return new Simulation(book, List.of(new PaidOffLoanRule()));
    }
}
