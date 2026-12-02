package com.closepf.comms.frontend.simulation;

/** What happened to a loan in a simulation, with how the page labels and colours it. */
public enum OutcomeKind {
    PLANNED("Planned", "default"),
    SKIPPED("Skipped", "secondary"),
    NO_STRATEGY("No strategy", "destructive"),
    FAILED("Failed", "destructive");

    private final String label;
    private final String badgeVariant;

    OutcomeKind(String label, String badgeVariant) {
        this.label = label;
        this.badgeVariant = badgeVariant;
    }

    public String label() {
        return label;
    }

    /** The Shadleaf badge variant. */
    public String badgeVariant() {
        return badgeVariant;
    }
}
