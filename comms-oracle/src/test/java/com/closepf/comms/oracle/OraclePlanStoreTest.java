package com.closepf.comms.oracle;

import static com.closepf.comms.oracle.OracleDatabase.entriesOf;
import static com.closepf.comms.oracle.OracleDatabase.rows;
import static com.closepf.comms.oracle.OracleDatabase.rowsOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.closepf.comms.persistence.SaveResult;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.Strategy;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;

/** Runs the store against a real Oracle (see {@link OracleDatabase}; Docker must be running). */
class OraclePlanStoreTest {

    private static final LocalDate ANCHOR = LocalDate.of(2026, 12, 1);
    private static final LoanReference LOAN = new LoanReference("5000012232", "01");
    private static final Strategy REPRESENTATION = Pathways.NON_DIGITAL_REPRESENTATION;

    private OraclePlanStore arrears;

    @BeforeEach
    void anEmptyTable() throws SQLException {
        OracleDatabase.emptyTheTable();
        arrears = OracleDatabase.storeFor(ProcessType.ARREARS);
    }

    @Test
    void nothingIsPlannedUntilSomethingIsSaved() {
        assertEquals(Optional.empty(), arrears.plannedStrategy(LOAN, ANCHOR));
    }

    @Test
    void savingKeepsEveryCommunicationAsAPlannedRowDatedFromTheAnchorDate() throws SQLException {
        var entries = entriesOf(LOAN, REPRESENTATION, ANCHOR);

        assertEquals(new SaveResult.Saved(), arrears.save(entries));

        assertEquals(Optional.of("MP_NON_DIGI_REP"), arrears.plannedStrategy(LOAN, ANCHOR));
        assertEquals(rowsOf(ProcessType.ARREARS, entries), rows(""));
    }

    @Test
    void savingTheSamePlanAgainSavesNothingMoreAndNamesTheStrategyAlreadyThere() throws SQLException {
        var entries = entriesOf(LOAN, REPRESENTATION, ANCHOR);
        arrears.save(entries);

        assertEquals(new SaveResult.AlreadyPlanned("MP_NON_DIGI_REP"), arrears.save(entries));
        assertEquals(rowsOf(ProcessType.ARREARS, entries), rows(""));
    }

    @Test
    void aPlanOfAnotherStrategyForTheSameLoanAndAnchorDateIsRefusedByTheTableItselfAndKeepsNothing() throws SQLException {
        var entries = entriesOf(LOAN, REPRESENTATION, ANCHOR);
        arrears.save(entries);

        assertEquals(new SaveResult.AlreadyPlanned("MP_NON_DIGI_REP"),
                arrears.save(entriesOf(LOAN, Pathways.NON_DIGITAL_TECHNICAL_DEFAULT, ANCHOR)));
        assertEquals(rowsOf(ProcessType.ARREARS, entries), rows(""));
    }

    @Test
    void thePlanOfAnotherAnchorDateOrAnotherLoanIsIndependent() {
        arrears.save(entriesOf(LOAN, REPRESENTATION, ANCHOR));

        assertEquals(Optional.empty(), arrears.plannedStrategy(LOAN, ANCHOR.plusDays(1)));
        assertEquals(Optional.empty(), arrears.plannedStrategy(new LoanReference("5000012232", "02"), ANCHOR));
    }

    @Test
    void eachProcessKeepsItsOwnPlans() throws SQLException {
        var shortfall = OracleDatabase.storeFor(ProcessType.SHORTFALL);
        var entries = entriesOf(LOAN, REPRESENTATION, ANCHOR);
        arrears.save(entries);

        assertEquals(Optional.empty(), shortfall.plannedStrategy(LOAN, ANCHOR));
        assertEquals(new SaveResult.Saved(), shortfall.save(entries));
        assertEquals(rowsOf(ProcessType.SHORTFALL, entries), rows("WHERE PROCESS_TYPE = 'SHORTFALL'"));
    }

    @Test
    void theSameLoanNumberInAnotherContextIsAnotherLoan() throws SQLException {
        var cl = OracleDatabase.storeFor(ProcessType.ARREARS, "CL");
        var entries = entriesOf(LOAN, REPRESENTATION, ANCHOR);
        arrears.save(entries);

        assertEquals(Optional.empty(), cl.plannedStrategy(LOAN, ANCHOR));
        assertEquals(new SaveResult.Saved(), cl.save(entries));
        assertEquals(rowsOf(ProcessType.ARREARS, "PL", entries), rows("WHERE CONTEXT = 'PL'"));
        assertEquals(rowsOf(ProcessType.ARREARS, "CL", entries), rows("WHERE CONTEXT = 'CL'"));
    }

    @Test
    void aDatabaseFailureOtherThanAlreadyPlannedIsReported() throws SQLException {
        try (Connection connection = OracleDatabase.dataSource().getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE COMMS_ENTRY RENAME TO COMMS_ENTRY_AWAY");
            try {
                assertThrows(DataAccessException.class, () -> arrears.save(entriesOf(LOAN, REPRESENTATION, ANCHOR)));
            } finally {
                statement.execute("ALTER TABLE COMMS_ENTRY_AWAY RENAME TO COMMS_ENTRY");
            }
        }
    }
}
