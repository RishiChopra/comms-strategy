package com.closepf.comms.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Root of the {@code communication:} section of the YAML. A key that is not one of ours (a typo such as
 * {@code temlate}) stops the job at startup instead of being ignored.
 */
@ConfigurationProperties(prefix = "communication", ignoreUnknownFields = false)
public record CommunicationSettings(List<StrategyProperties> strategies) {
}
