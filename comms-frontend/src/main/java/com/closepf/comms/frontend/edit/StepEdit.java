package com.closepf.comms.frontend.edit;

/** What the presenter has typed for one communication, as text; nothing is checked yet. Each carries its own code. */
public record StepEdit(String code, String channel, String day, String template) {

    public StepEdit {
        code = clean(code);
        channel = clean(channel);
        day = clean(day);
        template = clean(template);
    }

    private static String clean(String text) {
        return text == null ? "" : text.trim();
    }
}
