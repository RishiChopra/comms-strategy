package com.closepf.comms.frontend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** {@code frontend.notice} is shown at the top of every page when it is not blank, for example "placeholder values". */
@ConfigurationProperties("frontend")
public record FrontendSettings(@DefaultValue("") String notice) {
}
