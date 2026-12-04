package com.closepf.comms.oracle;

import com.closepf.comms.persistence.PlanStore;
import com.closepf.comms.persistence.SaveResult;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

/**
 * Keeps plans in the {@code COMMS_ENTRY} table, for one process. A plan is saved in one transaction, and the table's
 * unique key decides "already planned": if another run saved a plan for the same loan and anchor date first, the insert fails, nothing of this
 * plan is kept, and the strategy the other run saved is reported.
 */
public class OraclePlanStore implements PlanStore {

    private static final String PLANNED_STRATEGY = """
            SELECT STRATEGY_NAME FROM COMMS_ENTRY
            WHERE PROCESS_TYPE = ? AND LOAN_NUMBER = ? AND LOAN_SUFFIX = ? AND ANCHOR_DATE = ?
            FETCH FIRST 1 ROWS ONLY""";

    private static final String INSERT = """
            INSERT INTO COMMS_ENTRY (PROCESS_TYPE, LOAN_NUMBER, LOAN_SUFFIX, ANCHOR_DATE, ORIGIN, STRATEGY_NAME,
                                     STEP_NUMBER, STEP_CODE, CHANNEL, TEMPLATE_KEY, DUE_DATE)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""";

    /** ORA-00001, unique constraint violated. */
    private static final int ORACLE_UNIQUE_VIOLATION = 1;

    private final DataSource dataSource;
    private final ProcessType process;

    public OraclePlanStore(DataSource dataSource, ProcessType process) {
        if (dataSource == null || process == null) {
            throw new IllegalArgumentException("An Oracle plan store needs a data source and a process");
        }
        this.dataSource = dataSource;
        this.process = process;
    }

    @Override
    public Optional<String> plannedStrategy(LoanReference loan, LocalDate anchorDate) {
        try (Connection connection = dataSource.getConnection()) {
            return plannedStrategy(connection, loan, anchorDate);
        } catch (SQLException e) {
            throw new PlanStoreException("Could not look up the plan of loan " + loan, e);
        }
    }

    @Override
    public SaveResult saveUnlessPlanned(List<PlannedEntry> entries) {
        PlannedEntry first = entries.getFirst();
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                insert(connection, entries);
                connection.commit();
                return new SaveResult.Saved();
            } catch (SQLException e) {
                connection.rollback();
                if (!isUniqueViolation(e)) {
                    throw e;
                }
                return new SaveResult.AlreadyPlanned(plannedStrategy(connection, first.loan(), first.anchorDate())
                        .orElseThrow(() -> new PlanStoreException("Loan " + first.loan() + " was reported as already planned, but no plan is saved", e)));
            }
        } catch (SQLException e) {
            throw new PlanStoreException("Could not save the plan of loan " + first.loan(), e);
        }
    }

    private void insert(Connection connection, List<PlannedEntry> entries) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
            int stepNumber = 0;
            for (PlannedEntry entry : entries) {
                var communication = entry.scheduled().communication();
                statement.setString(1, process.name());
                statement.setString(2, entry.loan().loanNumber());
                statement.setString(3, entry.loan().loanSuffix());
                statement.setObject(4, entry.anchorDate());
                statement.setString(5, entry.origin());
                statement.setString(6, entry.strategyName());
                statement.setInt(7, ++stepNumber);
                statement.setString(8, communication.code());
                statement.setString(9, communication.channel().name());
                if (communication.template().isEmpty()) {
                    statement.setNull(10, Types.VARCHAR);
                } else {
                    statement.setString(10, communication.template());
                }
                statement.setObject(11, entry.scheduled().dueDate());
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    private Optional<String> plannedStrategy(Connection connection, LoanReference loan, LocalDate anchorDate) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(PLANNED_STRATEGY)) {
            statement.setString(1, process.name());
            statement.setString(2, loan.loanNumber());
            statement.setString(3, loan.loanSuffix());
            statement.setObject(4, anchorDate);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? Optional.of(result.getString(1)) : Optional.empty();
            }
        }
    }

    private static boolean isUniqueViolation(SQLException e) {
        for (SQLException cause = e; cause != null; cause = cause.getNextException()) {
            if (cause.getErrorCode() == ORACLE_UNIQUE_VIOLATION) {
                return true;
            }
        }
        return false;
    }
}
