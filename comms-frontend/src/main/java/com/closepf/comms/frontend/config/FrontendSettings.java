package com.closepf.comms.frontend.config;

import com.closepf.comms.frontend.simulation.SampleLoan;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * {@code frontend.notice} is shown at the top of every page when it is not blank, for example "placeholder values".
 * {@code frontend.sample-loans} are the invented loans the simulation page offers.
 */
@ConfigurationProperties("frontend")
public record FrontendSettings(@DefaultValue("") String notice, @DefaultValue List<SampleLoan> sampleLoans) {
}
