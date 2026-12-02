package com.closepf.comms.config;

import com.closepf.comms.strategy.StrategyBook;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Builds the {@link StrategyBook} from YAML at startup, so a bad configuration stops the job before it touches data. */
@Configuration
@EnableConfigurationProperties(CommunicationSettings.class)
public class CommsConfiguration {

    @Bean
    StrategyBook strategyBook(CommunicationSettings properties) {
        return StrategyBooks.from(properties.strategies());
    }
}
