package io.github.pedroodesu.orderflow.invoice;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Types;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Calls the PL/SQL accounts receivable rules. */
@Repository
public class ReceivableRepository {

    private final JdbcTemplate jdbcTemplate;

    public ReceivableRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Applies a payment and returns the new invoice status. */
    public String applyPayment(String invoiceNumber, BigDecimal amount) {
        return jdbcTemplate.execute((ConnectionCallback<String>) (Connection connection) -> {
            try (CallableStatement call = connection.prepareCall(
                    "{call receivable_api.apply_payment(?, ?, ?)}")) {
                call.setString(1, invoiceNumber);
                call.setBigDecimal(2, amount);
                call.registerOutParameter(3, Types.VARCHAR);
                call.execute();
                return call.getString(3);
            }
        });
    }
}
