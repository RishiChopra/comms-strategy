package com.closepf.comms.arrears.eligibility;

import com.closepf.comms.config.CommsConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

/**
 * Runs once and exits. The exit code is not zero when startup or the candidate source fails; a failed candidate is
 * only logged.
 */
@SpringBootApplication
@Import(CommsConfiguration.class)
public class ArrearsEligibilityApplication {

    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(ArrearsEligibilityApplication.class, args)));
    }
}
