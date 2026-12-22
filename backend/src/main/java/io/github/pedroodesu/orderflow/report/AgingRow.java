package io.github.pedroodesu.orderflow.report;

import java.math.BigDecimal;

/** Open invoice balance of one customer, split by how late it is. */
public record AgingRow(
        String customerName,
        BigDecimal currentAmount,
        BigDecimal days1To30,
        BigDecimal days31To60,
        BigDecimal days61To90,
        BigDecimal over90Days,
        BigDecimal total) {
}
