package com.closepf.comms.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Root of the {@code communication:} section of the YAML. */
@ConfigurationProperties("communication")
public record CommunicationSettings(List<StrategyProperties> strategies) {
}
