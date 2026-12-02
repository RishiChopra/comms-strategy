package com.closepf.comms.frontend.edit;

/**
 * What the presenter has typed for one communication, as text; nothing is checked yet. The {@code code} only matters for a
 * communication the presenter added: a configured communication always keeps its configured code.
 */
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
