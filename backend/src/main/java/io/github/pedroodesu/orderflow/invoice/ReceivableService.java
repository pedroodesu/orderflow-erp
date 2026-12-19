package io.github.pedroodesu.orderflow.invoice;

import java.math.BigDecimal;
import java.sql.SQLException;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Accounts receivable operations. The rules live in the database. */
@Service
public class ReceivableService {

    private final ReceivableRepository repository;

    public ReceivableService(ReceivableRepository repository) {
        this.repository = repository;
    }

    /** Applies a payment and turns the database errors into HTTP statuses. */
    @Transactional
    public String applyPayment(String invoiceNumber, BigDecimal amount) {
        try {
            return repository.applyPayment(invoiceNumber, amount);
        } catch (DataAccessException e) {
            switch (sqlErrorCode(e)) {
                case 20001 -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found");
                case 20002 -> throw new ResponseStatusException(HttpStatus.CONFLICT, "Invoice is already paid");
                case 20003 -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment must be greater than zero");
                case 20004 -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment exceeds the invoice balance");
                default -> throw e;
            }
        }
    }

    // The Oracle driver wraps its own exception inside the SQLException,
    // so the whole cause chain is searched
    private static int sqlErrorCode(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql) {
                return sql.getErrorCode();
            }
        }
        return 0;
    }
}
