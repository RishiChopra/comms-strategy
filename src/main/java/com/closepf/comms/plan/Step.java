package com.closepf.comms.plan;

/** One line of a sequence, as written in configuration: "on day 30, send this letter". */
public record Step(String code, Channel channel, int day, String template) {

    public Step {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("A step needs a code");
        }
        if (channel == null) {
            throw new IllegalArgumentException("Step " + code + " needs a channel");
        }
        if (day < 0) {
            throw new IllegalArgumentException("Step " + code + " has a negative day: " + day);
        }
        if (template == null || template.isBlank()) {
            throw new IllegalArgumentException("Step " + code + " needs a template");
        }
    }
}
