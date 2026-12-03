package com.closepf.comms.config;

import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The property names the {@code communication:} section may contain. Spring's own "unknown fields" check does not
 * see a misspelling inside a list entry (such as {@code temlate} in a sequence), so the names are checked here.
 */
final class YamlKeys {

    private static final String PREFIX = "communication.";

    private static final Pattern KNOWN = Pattern.compile(
            "communication\\.strategies\\[\\d+]\\.(name|criteria(\\..+|\\[.+])|sequence\\[\\d+]\\.(code|channel|day|template))");

    private YamlKeys() {
    }

    /** The names under {@code communication.} that are not part of the configuration, sorted. */
    static List<String> unknown(Collection<String> propertyNames) {
        return propertyNames.stream()
                .filter(name -> name.startsWith(PREFIX))
                .filter(name -> !KNOWN.matcher(name).matches())
                .sorted()
                .toList();
    }
}
