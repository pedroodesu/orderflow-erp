package io.github.pedroodesu.orderflow.report;

import java.math.BigDecimal;
import java.util.List;

/**
 * The trial balance lists every account with its totals. In double-entry
 * bookkeeping the total debits must always equal the total credits.
 */
public record TrialBalance(
        List<TrialBalanceLine> accounts,
        BigDecimal totalDebit,
        BigDecimal totalCredit,
        boolean balanced) {

    public static TrialBalance of(List<TrialBalanceLine> accounts) {
        BigDecimal debit = accounts.stream()
                .map(TrialBalanceLine::totalDebit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credit = accounts.stream()
                .map(TrialBalanceLine::totalCredit)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // compareTo ignores the scale, so 10.0 and 10.00 are equal
        return new TrialBalance(accounts, debit, credit, debit.compareTo(credit) == 0);
    }
}
