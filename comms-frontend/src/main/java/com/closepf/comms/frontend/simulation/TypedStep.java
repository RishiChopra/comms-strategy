package com.closepf.comms.frontend.simulation;

/** One communication of a trial strategy, as the presenter typed it: all text, trimmed, nothing checked yet. */
public record TypedStep(String code, String channel, String day, String template) {

    public TypedStep {
        code = TypedStrategy.clean(code);
        channel = TypedStrategy.clean(channel);
        day = TypedStrategy.clean(day);
        template = TypedStrategy.clean(template);
    }

    public static TypedStep blank() {
        return new TypedStep("", "", "", "");
    }

    boolean isBlank() {
        return code.isEmpty() && channel.isEmpty() && day.isEmpty() && template.isEmpty();
    }
}
