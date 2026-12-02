package com.closepf.comms.frontend.edit;

/** What the presenter has typed for one communication: its channel, day and template, as text. Nothing is checked yet. */
public record StepEdit(String channel, String day, String template) {

    public StepEdit {
        channel = clean(channel);
        day = clean(day);
        template = clean(template);
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
