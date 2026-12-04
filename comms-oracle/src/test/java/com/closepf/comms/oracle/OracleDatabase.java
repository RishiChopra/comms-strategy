package com.closepf.comms.oracle;

import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import com.closepf.comms.strategy.ScheduledCommunication;
import com.closepf.comms.strategy.Strategy;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import oracle.jdbc.pool.OracleDataSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.oracle.OracleContainer;

/**
 * The one Oracle (in a container, so Docker must be running) that all store tests share, started the first time a test
 * asks for it, with the real {@code comms-entry.sql} applied. Each test starts from an empty table.
 */
final class OracleDatabase {

    private static final OracleContainer ORACLE = new OracleContainer("gvenzl/oracle-free:slim-faststart");
    private static final DataSource DATA_SOURCE = start();

    private OracleDatabase() {
    }

    private static DataSource start() {
        try {
            ORACLE.start();
            var dataSource = new OracleDataSource();
            dataSource.setURL(ORACLE.getJdbcUrl());
            dataSource.setUser(ORACLE.getUsername());
            dataSource.setPassword(ORACLE.getPassword());
            try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement();
                 var ddl = OracleDatabase.class.getResourceAsStream("/db/comms-entry.sql")) {
                statement.execute(new String(ddl.readAllBytes(), StandardCharsets.UTF_8));
            }
            return dataSource;
        } catch (SQLException e) {
            throw new IllegalStateException("Could not prepare the Oracle database", e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static DataSource dataSource() {
        return DATA_SOURCE;
    }

    static OraclePlanStore storeFor(ProcessType process) {
        return storeFor(process, "PL");
    }

    static OraclePlanStore storeFor(ProcessType process, String context) {
        return new OraclePlanStore(new JdbcTemplate(DATA_SOURCE), new TransactionTemplate(new DataSourceTransactionManager(DATA_SOURCE)),
                process, context);
    }

    static void emptyTheTable() throws SQLException {
        try (Connection connection = DATA_SOURCE.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("DELETE FROM COMMS_ENTRY");
        }
    }

    /** What is stored, one text line per row, by loan and then place in the plan; {@code where} narrows it (or is empty). */
    static List<String> rows(String where) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (Connection connection = DATA_SOURCE.getConnection();
             Statement statement = connection.createStatement();
             var result = statement.executeQuery("SELECT PROCESS_TYPE || '|' || CONTEXT || '|' || LOAN_NUMBER || '|' || STRATEGY_NAME || '|' || STEP_CODE || '|' || CHANNEL"
                     + " || '|' || NVL(TEMPLATE_KEY, '-') || '|' || TO_CHAR(DUE_DATE, 'YYYY-MM-DD') || '|' || STATUS"
                     + " FROM COMMS_ENTRY " + where + " ORDER BY LOAN_NUMBER, STEP_NUMBER")) {
            while (result.next()) {
                rows.add(result.getString(1));
            }
        }
        return rows;
    }

    /** Every communication of the strategy for the loan, due as the planner dates them from the anchor date. */
    static List<PlannedEntry> entriesOf(LoanReference loan, Strategy strategy, LocalDate anchor) {
        return strategy.sequence().communications().stream()
                .map(c -> new PlannedEntry(loan, anchor, "AUTOMATED_UNPAIDS", strategy.name(), new ScheduledCommunication(c, c.dueOn(anchor))))
                .toList();
    }

    /** The rows that saving these entries (loans in ascending order, each in plan order) should leave, as {@link #rows} shows them. */
    static List<String> rowsOf(ProcessType process, List<PlannedEntry> entries) {
        return rowsOf(process, "PL", entries);
    }

    static List<String> rowsOf(ProcessType process, String context, List<PlannedEntry> entries) {
        return entries.stream()
                .map(e -> process + "|" + context + "|" + e.loan().loanNumber() + "|" + e.strategyName() + "|" + e.scheduled().communication().code()
                        + "|" + e.scheduled().communication().channel()
                        + "|" + (e.scheduled().communication().template().isEmpty() ? "-" : e.scheduled().communication().template())
                        + "|" + e.scheduled().dueDate() + "|PLANNED")
                .toList();
    }
}
