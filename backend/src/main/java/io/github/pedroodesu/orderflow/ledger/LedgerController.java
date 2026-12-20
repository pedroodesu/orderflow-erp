package io.github.pedroodesu.orderflow.ledger;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view of the general ledger. */
@RestController
public class LedgerController {

    private static final String FIND_ACCOUNTS = """
            SELECT account_code, name, account_type
              FROM gl_accounts
             ORDER BY account_code
            """;

    private final JdbcClient jdbc;

    public LedgerController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/ledger/accounts")
    public List<GlAccount> accounts() {
        return jdbc.sql(FIND_ACCOUNTS).query(GlAccount.class).list();
    }
}
