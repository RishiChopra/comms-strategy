package com.closepf.comms.config;

import com.closepf.comms.strategy.Communication;
import com.closepf.comms.strategy.Strategy;
import com.closepf.comms.strategy.StrategyBook;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Writes a strategy book as the {@code communication.strategies} YAML the jobs read, so a change made on the frontend
 * becomes a file that can be reviewed and committed like any other configuration change.
 */
public final class StrategyYaml {

    private static final Pattern PLAIN = Pattern.compile("[A-Za-z][A-Za-z0-9_.-]*");
    private static final Set<String> KEYWORDS = Set.of("true", "false", "yes", "no", "on", "off", "null", "y", "n");

    private StrategyYaml() {
    }

    public static String of(StrategyBook book) {
        StringBuilder yaml = new StringBuilder("communication:\n  strategies:\n");
        for (Strategy strategy : book.strategies()) {
            yaml.append("    - name: ").append(scalar(strategy.name())).append('\n');
            yaml.append("      criteria:\n");
            new TreeMap<>(strategy.criteria().conditions()).forEach((attribute, value) ->
                    yaml.append("        ").append(scalar(attribute)).append(": ").append(scalar(value)).append('\n'));
            yaml.append("      sequence:\n");
            strategy.sequence().communications().forEach(communication -> yaml.append(line(communication)));
        }
        return yaml.toString();
    }

    private static String line(Communication communication) {
        return "        - { code: " + scalar(communication.code())
                + ", channel: " + communication.channel().name()
                + ", day: " + communication.day()
                + ", template: " + scalar(communication.template()) + " }\n";
    }

    private static String scalar(String text) {
        if (PLAIN.matcher(text).matches() && !KEYWORDS.contains(text.toLowerCase())) {
            return text;
        }
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + '"';
    }
}
