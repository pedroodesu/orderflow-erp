package io.github.pedroodesu.orderflow.ledger;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view of the general ledger. */
@Tag(name = "Ledger", description = "Chart of accounts and double-entry journal")
@RestController
public class LedgerController {

    private static final String FIND_ACCOUNTS = """
            SELECT account_code, name, account_type
              FROM gl_accounts
             ORDER BY account_code
            """;

    // One row per journal line, in posting order
    private static final String FIND_ENTRIES = """
            SELECT e.entry_number,
                   e.entry_date,
                   e.description,
                   e.source_type,
                   a.account_code,
                   a.name AS account_name,
                   l.debit,
                   l.credit
              FROM gl_journal_entries e
              JOIN gl_journal_lines l ON l.entry_id = e.entry_id
              JOIN gl_accounts a ON a.account_id = l.account_id
             ORDER BY e.entry_id, l.line_number
            """;

    private final JdbcClient jdbc;

    public LedgerController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Operation(summary = "Lists the journal lines")
    @GetMapping("/api/ledger/entries")
    public List<JournalLine> entries() {
        return jdbc.sql(FIND_ENTRIES).query(JournalLine.class).list();
    }

    @Operation(summary = "Lists the chart of accounts")
    @GetMapping("/api/ledger/accounts")
    public List<GlAccount> accounts() {
        return jdbc.sql(FIND_ACCOUNTS).query(GlAccount.class).list();
    }
}
