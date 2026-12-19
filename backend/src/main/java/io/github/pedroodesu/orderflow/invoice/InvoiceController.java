package io.github.pedroodesu.orderflow.invoice;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Invoices and the payments received for them. */
@RestController
public class InvoiceController {

    // The balance is the invoice amount minus everything paid so far
    private static final String FIND_ALL = """
            SELECT i.invoice_number,
                   o.order_number,
                   c.name AS customer_name,
                   i.invoice_date,
                   i.due_date,
                   i.amount,
                   NVL(p.paid, 0) AS paid_amount,
                   i.amount - NVL(p.paid, 0) AS balance,
                   i.status
              FROM invoices i
              JOIN sales_orders o ON o.order_id = i.order_id
              JOIN customers c ON c.customer_id = i.customer_id
              LEFT JOIN (SELECT invoice_id, SUM(amount) AS paid
                           FROM payments
                          GROUP BY invoice_id) p ON p.invoice_id = i.invoice_id
             ORDER BY i.invoice_number
            """;

    private final JdbcClient jdbc;
    private final ReceivableService service;

    public InvoiceController(JdbcClient jdbc, ReceivableService service) {
        this.jdbc = jdbc;
        this.service = service;
    }

    @GetMapping("/api/invoices")
    public List<InvoiceSummary> list() {
        return jdbc.sql(FIND_ALL).query(InvoiceSummary.class).list();
    }

    @PostMapping("/api/invoices/{invoiceNumber}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, String> pay(
            @PathVariable String invoiceNumber, @Valid @RequestBody PaymentRequest request) {
        return Map.of(
                "invoiceNumber", invoiceNumber,
                "status", service.applyPayment(invoiceNumber, request.amount()));
    }
}
