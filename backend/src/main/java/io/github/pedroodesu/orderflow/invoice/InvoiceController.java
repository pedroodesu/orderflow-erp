package io.github.pedroodesu.orderflow.invoice;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view of invoices. They are created by the PL/SQL invoicing rule. */
@RestController
public class InvoiceController {

    private static final String FIND_ALL = """
            SELECT i.invoice_number,
                   o.order_number,
                   c.name AS customer_name,
                   i.invoice_date,
                   i.due_date,
                   i.amount,
                   i.status
              FROM invoices i
              JOIN sales_orders o ON o.order_id = i.order_id
              JOIN customers c ON c.customer_id = i.customer_id
             ORDER BY i.invoice_number
            """;

    private final JdbcClient jdbc;

    public InvoiceController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/invoices")
    public List<InvoiceSummary> list() {
        return jdbc.sql(FIND_ALL).query(InvoiceSummary.class).list();
    }
}
