package com.closepf.comms.frontend.edit;

/** One communication as the page shows it: the fixed code and the values as typed (or as configured when untouched). */
public record StepRow(String code, String channel, String day, String template) {
}
