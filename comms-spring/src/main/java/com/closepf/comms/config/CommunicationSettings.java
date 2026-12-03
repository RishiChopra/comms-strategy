package com.closepf.comms.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Root of the {@code communication:} section of the YAML. An unknown key at this level stops the job at startup.
 * Spring does not see an unknown key inside a list entry, but a misspelt code, channel, day or name, or a
 * misspelt template on a postal or email step, is refused by the core's own rules; a misspelt template on an SMS or
 * outbound dial is harmless because those have none.
 */
@ConfigurationProperties(prefix = "communication", ignoreUnknownFields = false)
public record CommunicationSettings(List<StrategyProperties> strategies) {
}
