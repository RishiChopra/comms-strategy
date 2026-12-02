package com.closepf.comms.config;

import java.util.List;
import java.util.Map;

/** One strategy as written in YAML: a name, the criteria it applies to and its sequence of communications. */
public record StrategyProperties(String name, Map<String, String> criteria, List<CommunicationProperties> sequence) {
}
