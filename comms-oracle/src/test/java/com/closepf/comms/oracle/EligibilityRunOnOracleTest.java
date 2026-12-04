package com.closepf.comms.oracle;

import static com.closepf.comms.oracle.OracleDatabase.entriesOf;
import static com.closepf.comms.oracle.OracleDatabase.rows;
import static com.closepf.comms.oracle.OracleDatabase.rowsOf;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.closepf.comms.eligibility.outcome.FailedCandidate;
import com.closepf.comms.eligibility.outcome.PlannedCandidate;
import com.closepf.comms.eligibility.outcome.SkippedCandidate;
import com.closepf.comms.eligibility.rule.EligibilityRule;
import com.closepf.comms.eligibility.run.EligibilityReport;
import com.closepf.comms.eligibility.run.EligibilityRun;
import com.closepf.comms.plan.Candidate;
import com.closepf.comms.plan.LoanReference;
import com.closepf.comms.plan.Planner;
import com.closepf.comms.strategy.Pathways;
import com.closepf.comms.strategy.Strategy;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The whole eligibility flow, with the four real pathways, saving to a real Oracle (see {@link OracleDatabase}). */
class EligibilityRunOnOracleTest {

    private static final LocalDate ANCHOR = LocalDate.of(2026, 12, 1);

    private final OraclePlanStore arrears = OracleDatabase.storeFor(ProcessType.ARREARS);
    private final Planner planner = new Planner(Pathways.BOOK);

    @BeforeEach
    void anEmptyTable() throws SQLException {
        OracleDatabase.emptyTheTable();
    }

    private static Candidate candidate(String loanNumber, String scenario, String customerType) {
        return new Candidate(new LoanReference(loanNumber, "01"), ANCHOR, "AUTOMATED_UNPAIDS", Pathways.attributes(scenario, customerType));
    }

    private static PlannedCandidate planned(Candidate candidate, Strategy strategy) {
        return new PlannedCandidate(candidate, entriesOf(candidate.loan(), strategy, ANCHOR));
    }

    private EligibilityReport run(List<EligibilityRule> rules, Candidate... candidates) {
        return new EligibilityRun(() -> Stream.of(candidates), planner, rules, arrears).run();
    }

    @Test
    void oneLoanOnEachPathwayIsPlannedAndEveryCommunicationIsStored() throws SQLException {
        var digitalRepresentation = candidate("5000012231", "REPRESENTATION", "DIGITAL");
        var digitalTechnicalDefault = candidate("5000012232", "TECHNICAL_DEFAULT", "DIGITAL");
        var nonDigitalRepresentation = candidate("5000012233", "REPRESENTATION", "NON_DIGITAL");
        var nonDigitalTechnicalDefault = candidate("5000012234", "TECHNICAL_DEFAULT", "NON_DIGITAL");
        var expected = List.of(
                planned(digitalRepresentation, Pathways.DIGITAL_REPRESENTATION),
                planned(digitalTechnicalDefault, Pathways.DIGITAL_TECHNICAL_DEFAULT),
                planned(nonDigitalRepresentation, Pathways.NON_DIGITAL_REPRESENTATION),
                planned(nonDigitalTechnicalDefault, Pathways.NON_DIGITAL_TECHNICAL_DEFAULT));

        var report = run(List.of(), digitalRepresentation, digitalTechnicalDefault, nonDigitalRepresentation, nonDigitalTechnicalDefault);

        assertEquals(new EligibilityReport(List.copyOf(expected)), report);
        assertEquals(45, rows("").size());
        assertEquals(rowsOf(ProcessType.ARREARS, expected.stream().flatMap(p -> p.entries().stream()).toList()), rows(""));
    }

    @Test
    void runningAgainSkipsEveryLoanAsAlreadyPlannedAndStoresNothingMore() throws SQLException {
        var first = candidate("5000012231", "REPRESENTATION", "NON_DIGITAL");
        var second = candidate("5000012232", "TECHNICAL_DEFAULT", "NON_DIGITAL");
        run(List.of(), first, second);
        var stored = rows("");

        var report = run(List.of(), first, second);

        var reason = "already planned for anchor date 2026-12-01";
        assertEquals(new EligibilityReport(List.of(new SkippedCandidate(first, reason), new SkippedCandidate(second, reason))), report);
        assertEquals(stored, rows(""));
    }

    @Test
    void aLoanThatNowMeetsAnotherStrategyForTheSameAnchorDateFailsAndStoresNothingMore() throws SQLException {
        var asNonDigital = candidate("5000012232", "REPRESENTATION", "NON_DIGITAL");
        var nowDigital = candidate("5000012232", "REPRESENTATION", "DIGITAL");
        run(List.of(), asNonDigital);
        var stored = rows("");

        var report = run(List.of(), nowDigital);

        var conflict = new IllegalStateException("loan 5000012232/01 is already planned for anchor date 2026-12-01 under strategy"
                + " 'MP_NON_DIGI_REP' but now meets strategy 'MP_DIGI_REP'; a loan must meet one strategy");
        assertEquals(new EligibilityReport(List.of(new FailedCandidate(nowDigital, conflict))), report);
        assertEquals(stored, rows(""));
    }

    @Test
    void aLoanThatARuleRefusesIsSkippedWithItsReasonAndNothingIsStoredForIt() throws SQLException {
        var refused = candidate("5000012233", "REPRESENTATION", "NON_DIGITAL");
        var accepted = candidate("5000012232", "REPRESENTATION", "NON_DIGITAL");
        EligibilityRule refuseLoan = c -> c.loan().loanNumber().equals("5000012233")
                ? Optional.of("payment arrangement in place") : Optional.empty();

        var report = run(List.of(refuseLoan), accepted, refused);

        assertEquals(new EligibilityReport(List.of(
                planned(accepted, Pathways.NON_DIGITAL_REPRESENTATION), new SkippedCandidate(refused, "payment arrangement in place"))), report);
        assertEquals(rowsOf(ProcessType.ARREARS, entriesOf(accepted.loan(), Pathways.NON_DIGITAL_REPRESENTATION, ANCHOR)), rows(""));
    }
}
