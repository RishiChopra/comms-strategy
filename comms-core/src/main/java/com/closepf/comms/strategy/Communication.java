package com.closepf.comms.strategy;

/**
 * One communication in a sequence, as written in configuration: "on day 6, send the reminder letter" or "on day 0, send the email" (day 0 is the anchor date itself, day 6 is six days after it, so day 6 is the 7th when the anchor is the 1st).
 * The template is required for the channels that use one (postal, email) and is empty for the others.
 */
public record Communication(String code, Channel channel, int day, String template) {

    public Communication {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("A communication needs a code");
        }
        if (channel == null) {
            throw new IllegalArgumentException("Communication " + code + " needs a channel");
        }
        if (day < 0) {
            throw new IllegalArgumentException("Communication " + code + " must be on day 0 (the anchor date) or later: " + day);
        }
        if (channel.needsTemplate() && (template == null || template.isBlank())) {
            throw new IllegalArgumentException("Communication " + code + " needs a template");
        }
        template = template == null ? "" : template.trim();
    }

    /** Day 0 is the anchor date itself; any later day is that many calendar days after it. */
    public java.time.LocalDate dueOn(java.time.LocalDate anchor) {
        return anchor.plusDays(day);
    }
}
