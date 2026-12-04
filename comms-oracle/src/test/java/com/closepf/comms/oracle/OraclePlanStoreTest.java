package com.closepf.comms.oracle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.closepf.comms.persistence.SaveResult;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.ScheduledCommunication;
import com.closepf.comms.strategy.Strategy;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;
import oracle.jdbc.pool.OracleDataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.oracle.OracleContainer;

/** Runs the store against a real Oracle in a container (Docker must be running), with the real {@code comms-entry.sql}. */
class OraclePlanStoreTest {

    private static final LocalDate ANCHOR = LocalDate.of(2026, 12, 1);
    private static final LoanReference LOAN = new LoanReference("5000012232", "01");
    private static final Strategy REPRESENTATION = Pathways.NON_DIGITAL_REPRESENTATION;

    private static final OracleContainer ORACLE = new OracleContainer("gvenzl/oracle-free:slim-faststart");

    private static DataSource dataSource;
    private OraclePlanStore arrears;

    @BeforeAll
    static void anOracleWithTheTable() throws Exception {
        ORACLE.start();
        var oracle = new OracleDataSource();
        oracle.setURL(ORACLE.getJdbcUrl());
        oracle.setUser(ORACLE.getUsername());
        oracle.setPassword(ORACLE.getPassword());
        dataSource = oracle;
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute(ddl());
        }
    }

    @AfterAll
    static void stopOracle() {
        ORACLE.stop();
    }

    @BeforeEach
    void anEmptyTable() throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("DELETE FROM COMMS_ENTRY");
        }
        arrears = storeFor(ProcessType.ARREARS);
    }

    private static OraclePlanStore storeFor(ProcessType process) {
        return new OraclePlanStore(new JdbcTemplate(dataSource), new TransactionTemplate(new DataSourceTransactionManager(dataSource)), process);
    }

    private static String ddl() throws IOException {
        try (var in = OraclePlanStoreTest.class.getResourceAsStream("/db/comms-entry.sql")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<PlannedEntry> entries(LoanReference loan, Strategy strategy, LocalDate anchor) {
        return strategy.sequence().communications().stream()
                .map(c -> new PlannedEntry(loan, anchor, "AUTOMATED_UNPAIDS", strategy.name(), new ScheduledCommunication(c, c.dueOn(anchor))))
                .toList();
    }

    /** The rows the representation plan should leave, as {@link #rows} shows them. */
    private static List<String> expectedRows() {
        return entries(LOAN, REPRESENTATION, ANCHOR).stream()
                .map(e -> e.scheduled())
                .sorted(java.util.Comparator.comparing(ScheduledCommunication::dueDate)
                        .thenComparing(s -> s.communication().code()))
                .map(s -> "ARREARS|5000012232|MP_NON_DIGI_REP|" + s.communication().code() + "|" + s.communication().channel()
                        + "|" + (s.communication().template().isEmpty() ? "-" : s.communication().template())
                        + "|" + s.dueDate() + "|PLANNED")
                .toList();
    }

    private List<String> rows(String where) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             var result = statement.executeQuery("SELECT PROCESS_TYPE || '|' || LOAN_NUMBER || '|' || STRATEGY_NAME || '|' || STEP_CODE || '|' || CHANNEL"
                     + " || '|' || NVL(TEMPLATE_KEY, '-') || '|' || TO_CHAR(DUE_DATE, 'YYYY-MM-DD') || '|' || STATUS"
                     + " FROM COMMS_ENTRY " + where + " ORDER BY DUE_DATE, STEP_NUMBER")) {
            while (result.next()) {
                rows.add(result.getString(1));
            }
        }
        return rows;
    }

    @Test
    void nothingIsPlannedUntilSomethingIsSaved() {
        assertEquals(Optional.empty(), arrears.plannedStrategy(LOAN, ANCHOR));
    }

    @Test
    void savingKeepsEveryCommunicationAsAPlannedRowDatedFromTheAnchorDate() throws SQLException {
        assertEquals(new SaveResult.Saved(), arrears.save(entries(LOAN, REPRESENTATION, ANCHOR)));

        assertEquals(Optional.of("MP_NON_DIGI_REP"), arrears.plannedStrategy(LOAN, ANCHOR));
        assertEquals(expectedRows(), rows(""));
    }

    @Test
    void savingTheSamePlanAgainSavesNothingMoreAndNamesTheStrategyAlreadyThere() throws SQLException {
        arrears.save(entries(LOAN, REPRESENTATION, ANCHOR));
        int saved = rows("").size();

        assertEquals(new SaveResult.AlreadyPlanned("MP_NON_DIGI_REP"), arrears.save(entries(LOAN, REPRESENTATION, ANCHOR)));
        assertEquals(saved, rows("").size());
    }

    @Test
    void aPlanOfAnotherStrategyForTheSameLoanAndAnchorDateIsRefusedByTheTableItselfAndKeepsNothing() throws SQLException {
        arrears.save(entries(LOAN, REPRESENTATION, ANCHOR));

        assertEquals(new SaveResult.AlreadyPlanned("MP_NON_DIGI_REP"), arrears.save(entries(LOAN, Pathways.NON_DIGITAL_TECHNICAL_DEFAULT, ANCHOR)));
        assertEquals(expectedRows(), rows(""));
    }

    @Test
    void thePlanOfAnotherAnchorDateOrAnotherLoanIsIndependent() {
        arrears.save(entries(LOAN, REPRESENTATION, ANCHOR));

        assertEquals(Optional.empty(), arrears.plannedStrategy(LOAN, ANCHOR.plusDays(1)));
        assertEquals(Optional.empty(), arrears.plannedStrategy(new LoanReference("5000012232", "02"), ANCHOR));
    }

    @Test
    void eachProcessKeepsItsOwnPlans() throws SQLException {
        var shortfall = storeFor(ProcessType.SHORTFALL);
        arrears.save(entries(LOAN, REPRESENTATION, ANCHOR));

        assertEquals(Optional.empty(), shortfall.plannedStrategy(LOAN, ANCHOR));
        assertEquals(new SaveResult.Saved(), shortfall.save(entries(LOAN, REPRESENTATION, ANCHOR)));
        assertEquals(REPRESENTATION.sequence().communications().size(), rows("WHERE PROCESS_TYPE = 'SHORTFALL'").size());
    }

    @Test
    void aDatabaseFailureOtherThanAlreadyPlannedIsReportedAndKeepsNothing() throws SQLException {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE COMMS_ENTRY RENAME TO COMMS_ENTRY_AWAY");
            try {
                assertThrows(DataAccessException.class, () -> arrears.save(entries(LOAN, REPRESENTATION, ANCHOR)));
            } finally {
                statement.execute("ALTER TABLE COMMS_ENTRY_AWAY RENAME TO COMMS_ENTRY");
            }
        }
    }
}
