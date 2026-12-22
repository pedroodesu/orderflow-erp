package io.github.pedroodesu.orderflow.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Financial reports. They only read data. */
@Tag(name = "Reports", description = "Trial balance, receivables aging and reconciliation")
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    // The balance follows the normal side of each account type:
    // debit for assets and expenses, credit for everything else
    private static final String TRIAL_BALANCE = """
            SELECT a.account_code,
                   a.name,
                   a.account_type,
                   NVL(SUM(l.debit), 0) AS total_debit,
                   NVL(SUM(l.credit), 0) AS total_credit,
                   CASE WHEN a.account_type IN ('ASSET', 'EXPENSE')
                        THEN NVL(SUM(l.debit), 0) - NVL(SUM(l.credit), 0)
                        ELSE NVL(SUM(l.credit), 0) - NVL(SUM(l.debit), 0)
                   END AS balance
              FROM gl_accounts a
              LEFT JOIN gl_journal_lines l ON l.account_id = a.account_id
             GROUP BY a.account_code, a.name, a.account_type
             ORDER BY a.account_code
            """;

    // Only invoices issued up to the date count, and only payments received up to it.
    // days_late is negative while the invoice is not yet due.
    // The date is cast to DATE because the driver sends a timestamp, and a
    // timestamp minus a date is an interval, not a number of days.
    private static final String AGING = """
            SELECT c.name AS customer_name,
                   NVL(SUM(CASE WHEN d.days_late <= 0 THEN d.balance END), 0) AS current_amount,
                   NVL(SUM(CASE WHEN d.days_late BETWEEN 1 AND 30 THEN d.balance END), 0) AS late_1_30,
                   NVL(SUM(CASE WHEN d.days_late BETWEEN 31 AND 60 THEN d.balance END), 0) AS late_31_60,
                   NVL(SUM(CASE WHEN d.days_late BETWEEN 61 AND 90 THEN d.balance END), 0) AS late_61_90,
                   NVL(SUM(CASE WHEN d.days_late > 90 THEN d.balance END), 0) AS late_over_90,
                   SUM(d.balance) AS total
              FROM (SELECT i.customer_id,
                           i.amount - NVL(p.paid, 0) AS balance,
                           CAST(:asOf AS DATE) - TRUNC(i.due_date) AS days_late
                      FROM invoices i
                      LEFT JOIN (SELECT invoice_id, SUM(amount) AS paid
                                   FROM payments
                                  WHERE TRUNC(payment_date) <= CAST(:asOf AS DATE)
                                  GROUP BY invoice_id) p ON p.invoice_id = i.invoice_id
                     WHERE TRUNC(i.invoice_date) <= CAST(:asOf AS DATE)) d
              JOIN customers c ON c.customer_id = d.customer_id
             WHERE d.balance > 0
             GROUP BY c.name
             ORDER BY c.name
            """;

    private static final String LEDGER_RECEIVABLES = """
            SELECT NVL(SUM(l.debit - l.credit), 0)
              FROM gl_journal_lines l
              JOIN gl_accounts a ON a.account_id = l.account_id
             WHERE a.account_code = '1100'
            """;

    private static final String INVOICES_RECEIVABLES = """
            SELECT (SELECT NVL(SUM(amount), 0) FROM invoices)
                 - (SELECT NVL(SUM(amount), 0) FROM payments)
              FROM dual
            """;

    private final JdbcClient jdbc;

    public ReportController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Operation(summary = "Trial balance, with a check that debits equal credits")
    @GetMapping("/trial-balance")
    public TrialBalance trialBalance() {
        return TrialBalance.of(jdbc.sql(TRIAL_BALANCE).query(TrialBalanceLine.class).list());
    }

    /** Open invoices by age. The date defaults to today. */
    @Operation(summary = "Open invoice balance by age (asOf defaults to today)")
    @GetMapping("/receivables-aging")
    public List<AgingRow> receivablesAging(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        LocalDate date = asOf != null ? asOf : LocalDate.now();
        return jdbc.sql(AGING)
                .param("asOf", date)
                .query((rs, rowNum) -> new AgingRow(
                        rs.getString("customer_name"),
                        rs.getBigDecimal("current_amount"),
                        rs.getBigDecimal("late_1_30"),
                        rs.getBigDecimal("late_31_60"),
                        rs.getBigDecimal("late_61_90"),
                        rs.getBigDecimal("late_over_90"),
                        rs.getBigDecimal("total")))
                .list();
    }

    @Operation(summary = "Compares the ledger receivables balance with the open invoices")
    @GetMapping("/receivables-reconciliation")
    public ReceivablesReconciliation receivablesReconciliation() {
        BigDecimal ledger = jdbc.sql(LEDGER_RECEIVABLES).query(BigDecimal.class).single();
        BigDecimal invoices = jdbc.sql(INVOICES_RECEIVABLES).query(BigDecimal.class).single();
        return ReceivablesReconciliation.of(ledger, invoices);
    }
}
