package com.closepf.comms.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Root of the {@code communications:} section of the YAML. */
@ConfigurationProperties("communications")
public record CommsProperties(List<StrategyProperties> strategies) {
}
