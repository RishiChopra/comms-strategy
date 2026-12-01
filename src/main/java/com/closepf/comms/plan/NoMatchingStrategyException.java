package com.closepf.comms.plan;

import java.util.Map;

/** No configured strategy fits this candidate. */
public class NoMatchingStrategyException extends RuntimeException {

    public NoMatchingStrategyException(Map<String, String> attributes) {
        super("No strategy matches " + attributes);
    }
}
