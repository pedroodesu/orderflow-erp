package io.github.pedroodesu.orderflow.report;

import java.math.BigDecimal;

/**
 * Compares the Accounts Receivable account of the ledger with the open balance
 * of the invoices. A difference means that something was posted wrongly.
 */
public record ReceivablesReconciliation(
        BigDecimal ledgerBalance,
        BigDecimal invoicesBalance,
        BigDecimal difference,
        boolean reconciled) {

    public static ReceivablesReconciliation of(BigDecimal ledger, BigDecimal invoices) {
        BigDecimal difference = ledger.subtract(invoices);
        return new ReceivablesReconciliation(
                ledger, invoices, difference, difference.signum() == 0);
    }
}
