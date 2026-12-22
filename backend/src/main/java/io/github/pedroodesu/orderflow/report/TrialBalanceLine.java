package io.github.pedroodesu.orderflow.report;

import java.math.BigDecimal;

/** One account of the trial balance. */
public record TrialBalanceLine(
        String accountCode,
        String name,
        String accountType,
        BigDecimal totalDebit,
        BigDecimal totalCredit,
        BigDecimal balance) {
}
