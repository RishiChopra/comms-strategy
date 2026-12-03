package com.closepf.comms.frontend.view;

import com.closepf.comms.strategy.Channel;

/** One communication on a strategy's timeline. {@code offsetPercent} is how far along the line it sits (0 = day 0, the anchor date, 100 = the last step). */
public record TimelineStep(String code, Channel channel, int day, String template, int offsetPercent) {
}
