package com.closepf.comms.config;

import com.closepf.comms.strategy.StrategyBook;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.env.Environment;
import org.springframework.core.env.PropertySource;

/** Builds the {@link StrategyBook} from YAML at startup, so a bad configuration stops the job before it touches data. */
@Configuration
@EnableConfigurationProperties(CommunicationSettings.class)
public class CommsConfiguration {

    @Bean
    StrategyBook strategyBook(CommunicationSettings properties, Environment environment) {
        var unknown = YamlKeys.unknown(communicationPropertyNames(environment));
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("Unknown keys under communication (a misspelling?): " + unknown);
        }
        return StrategyBooks.from(properties.strategies());
    }

    private static List<String> communicationPropertyNames(Environment environment) {
        var names = new ArrayList<String>();
        if (environment instanceof ConfigurableEnvironment configurable) {
            for (PropertySource<?> source : configurable.getPropertySources()) {
                if (source instanceof EnumerablePropertySource<?> enumerable) {
                    names.addAll(Arrays.asList(enumerable.getPropertyNames()));
                }
            }
        }
        return names;
    }
}
