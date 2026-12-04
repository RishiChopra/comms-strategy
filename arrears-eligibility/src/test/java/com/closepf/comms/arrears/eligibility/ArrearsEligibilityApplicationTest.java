package com.closepf.comms.arrears.eligibility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.closepf.comms.oracle.OraclePlanStore;
import com.closepf.comms.persistence.PlanStore;
import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.StrategyBook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Starts the whole job. No database is needed: there are no candidates yet, so the store is never called. */
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(properties = "spring.datasource.url=jdbc:oracle:thin:@//localhost:1521/FREEPDB1")
class ArrearsEligibilityApplicationTest {

    @Autowired
    private StrategyBook strategyBook;

    @Autowired
    private PlanStore planStore;

    @Test
    void startsWithTheFourPathwaysAndTheOracleStoreAndRunsOnce(CapturedOutput output) {
        assertEquals(Pathways.BOOK, strategyBook);
        assertInstanceOf(OraclePlanStore.class, planStore);
        assertTrue(output.getOut().contains(
                "Arrears eligibility run: 0 candidates: 0 planned (0 communications), 0 skipped, 0 without a strategy, 0 failed"));
    }
}
