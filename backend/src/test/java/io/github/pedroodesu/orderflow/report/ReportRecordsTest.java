package io.github.pedroodesu.orderflow.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Plain unit tests: no Spring and no database. */
class ReportRecordsTest {

    private static TrialBalanceLine line(String code, String debit, String credit) {
        return new TrialBalanceLine(
                code, "Account " + code, "ASSET",
                new BigDecimal(debit), new BigDecimal(credit), BigDecimal.ZERO);
    }

    @Test
    void trialBalanceIsBalancedWhenTotalsMatch() {
        TrialBalance report = TrialBalance.of(List.of(
                line("1100", "100.00", "0"),
                line("4000", "0", "100")));

        assertTrue(report.balanced());
        assertEquals(0, new BigDecimal("100").compareTo(report.totalDebit()));
    }

    @Test
    void trialBalanceDetectsDifference() {
        TrialBalance report = TrialBalance.of(List.of(
                line("1100", "100", "0"),
                line("4000", "0", "90")));

        assertFalse(report.balanced());
    }

    @Test
    void reconciliationFlagsDifference() {
        assertTrue(ReceivablesReconciliation
                .of(new BigDecimal("641.00"), new BigDecimal("641")).reconciled());
        assertFalse(ReceivablesReconciliation
                .of(new BigDecimal("641"), new BigDecimal("600")).reconciled());
    }
}
