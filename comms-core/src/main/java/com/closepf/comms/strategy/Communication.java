package com.closepf.comms.strategy;

/**
 * One communication in a sequence, as written in configuration: "on day 6, send the reminder letter" or "on day 1, send the email".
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
            throw new IllegalArgumentException("Communication " + code + " has a negative day: " + day);
        }
        if (channel.needsTemplate() && (template == null || template.isBlank())) {
            throw new IllegalArgumentException("Communication " + code + " needs a template");
        }
        template = template == null ? "" : template.trim();
    }
}
