package com.closepf.comms.oracle;

import com.closepf.comms.persistence.PlanStore;
import com.closepf.comms.persistence.SaveResult;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.PlannedEntry;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Keeps plans in the {@code COMMS_ENTRY} table, for one process and context (PL, CL). A plan is saved in one transaction,
 * and the table's unique key decides "already planned": if another run saved a plan for the same loan and anchor date
 * first, the insert fails, nothing of this plan is kept, and the strategy the other run saved is reported.
 */
public class OraclePlanStore implements PlanStore {

    private static final String PLANNED_STRATEGY = """
            SELECT STRATEGY_NAME FROM COMMS_ENTRY
            WHERE PROCESS_TYPE = ? AND CONTEXT = ? AND LOAN_NUMBER = ? AND LOAN_SUFFIX = ? AND ANCHOR_DATE = ?
            FETCH FIRST 1 ROWS ONLY""";

    private static final String INSERT = """
            INSERT INTO COMMS_ENTRY (PROCESS_TYPE, CONTEXT, LOAN_NUMBER, LOAN_SUFFIX, ANCHOR_DATE, ORIGIN, STRATEGY_NAME,
                                     STEP_NUMBER, STEP_CODE, CHANNEL, TEMPLATE_KEY, DUE_DATE)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""";

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;
    private final ProcessType process;
    private final String context;

    public OraclePlanStore(JdbcTemplate jdbc, TransactionTemplate transactions, ProcessType process, String context) {
        this.jdbc = jdbc;
        this.transactions = transactions;
        this.process = process;
        this.context = context;
    }

    @Override
    public Optional<String> plannedStrategy(LoanReference loan, LocalDate anchorDate) {
        return jdbc.queryForList(PLANNED_STRATEGY, String.class, process.name(), context, loan.loanNumber(), loan.loanSuffix(), anchorDate)
                .stream().findFirst();
    }

    @Override
    public SaveResult saveUnlessPlanned(List<PlannedEntry> entries) {
        PlannedEntry first = entries.getFirst();
        try {
            transactions.executeWithoutResult(status -> insert(entries));
            return new SaveResult.Saved();
        } catch (DuplicateKeyException alreadyPlanned) {
            return new SaveResult.AlreadyPlanned(plannedStrategy(first.loan(), first.anchorDate()).orElseThrow(() -> alreadyPlanned));
        }
    }

    private void insert(List<PlannedEntry> entries) {
        jdbc.batchUpdate(INSERT, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement statement, int index) throws SQLException {
                PlannedEntry entry = entries.get(index);
                var communication = entry.scheduled().communication();
                statement.setString(1, process.name());
                statement.setString(2, context);
                statement.setString(3, entry.loan().loanNumber());
                statement.setString(4, entry.loan().loanSuffix());
                statement.setObject(5, entry.anchorDate());
                statement.setString(6, entry.origin());
                statement.setString(7, entry.strategyName());
                statement.setInt(8, index + 1);
                statement.setString(9, communication.code());
                statement.setString(10, communication.channel().name());
                statement.setString(11, communication.template().isEmpty() ? null : communication.template());
                statement.setObject(12, entry.scheduled().dueDate());
            }

            @Override
            public int getBatchSize() {
                return entries.size();
            }
        });
    }
}
