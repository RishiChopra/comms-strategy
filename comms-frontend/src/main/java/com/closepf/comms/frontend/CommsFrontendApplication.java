package com.closepf.comms.frontend;

import com.closepf.comms.config.CommsConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Import;

/** The strategies come from the same YAML configuration the batch jobs use (the {@code communication} section). */
@SpringBootApplication
@ConfigurationPropertiesScan
@Import(CommsConfiguration.class)
public class CommsFrontendApplication {

    public static void main(String[] args) {
        SpringApplication.run(CommsFrontendApplication.class, args);
    }
}
