package io.github.pedroodesu.orderflow.order;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One row of the sales order list. */
public record OrderSummary(
        String orderNumber,
        String customerName,
        String status,
        LocalDate orderDate,
        BigDecimal totalAmount) {
}
