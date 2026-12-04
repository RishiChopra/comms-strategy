package com.closepf.comms.arrears.eligibility;

import com.closepf.comms.eligibility.run.EligibilityRun;
import com.closepf.comms.eligibility.source.CandidateSource;
import com.closepf.comms.oracle.OraclePlanStore;
import com.closepf.comms.oracle.ProcessType;
import com.closepf.comms.persistence.PlanStore;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.StrategyBook;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
class ArrearsEligibilityConfiguration {

    @Bean
    PlanStore planStore(JdbcTemplate jdbc, TransactionTemplate transactions) {
        return new OraclePlanStore(jdbc, transactions, ProcessType.ARREARS, "PL");
    }

    /** Supplies nothing until the arrears candidate query is added. */
    @Bean
    CandidateSource candidateSource() {
        return Stream::empty;
    }

    /** No eligibility rules yet. */
    @Bean
    EligibilityRun eligibilityRun(CandidateSource source, StrategyBook book, PlanStore store) {
        return new EligibilityRun(source, new Planner(book), List.of(), store);
    }
}
