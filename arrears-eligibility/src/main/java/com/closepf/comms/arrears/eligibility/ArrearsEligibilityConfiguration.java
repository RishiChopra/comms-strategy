package com.closepf.comms.arrears.eligibility;

import com.closepf.comms.oracle.OraclePlanStore;
import com.closepf.comms.oracle.ProcessType;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.StrategyBook;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/** What every context shares: the strategies and the comms database that holds the plans. */
@Configuration
@EnableConfigurationProperties(ArrearsSettings.class)
class ArrearsEligibilityConfiguration {

    @Bean
    Planner planner(StrategyBook book) {
        return new Planner(book);
    }

    @Bean
    PlanStores planStores(JdbcTemplate jdbc, TransactionTemplate transactions) {
        return context -> new OraclePlanStore(jdbc, transactions, ProcessType.ARREARS, context);
    }
}
