package com.closepf.comms.config;

import com.closepf.comms.strategy.Channel;

/** One communication as written in YAML. {@code day} is boxed so a missing value is reported, not read as a default day. */
public record CommunicationProperties(String code, Channel channel, Integer day, String template) {
}
