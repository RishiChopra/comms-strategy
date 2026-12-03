package com.closepf.comms.strategy;

/** How a message reaches the customer, named as the business names it. */
public enum Channel {
    POSTAL(true), EMAIL(true), SMS(false), OUTBOUND_DIAL(false);

    private final boolean needsTemplate;

    Channel(boolean needsTemplate) {
        this.needsTemplate = needsTemplate;
    }

    /** Postal and email are built from a template; an SMS or an outbound dial has none for now. */
    public boolean needsTemplate() {
        return needsTemplate;
    }
}
