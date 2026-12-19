package io.github.pedroodesu.orderflow.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One row of the invoice list. */
public record InvoiceSummary(
        String invoiceNumber,
        String orderNumber,
        String customerName,
        LocalDate invoiceDate,
        LocalDate dueDate,
        BigDecimal amount,
        BigDecimal paidAmount,
        BigDecimal balance,
        String status) {
}
