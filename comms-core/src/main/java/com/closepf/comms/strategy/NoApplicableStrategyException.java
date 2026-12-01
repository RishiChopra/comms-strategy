package com.closepf.comms.strategy;

import java.util.Map;

/** No configured strategy applies to this candidate, so it would get no communications. */
public class NoApplicableStrategyException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NoApplicableStrategyException(Map<String, String> attributes) {
        super("No strategy applies to " + attributes);
    }
}
