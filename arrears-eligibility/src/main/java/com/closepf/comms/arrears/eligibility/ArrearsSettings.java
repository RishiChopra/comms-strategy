package com.closepf.comms.arrears.eligibility;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** {@code arrears.active-contexts}: the contexts a launch runs, in this order. */
@ConfigurationProperties("arrears")
public record ArrearsSettings(@DefaultValue List<String> activeContexts) {
}
