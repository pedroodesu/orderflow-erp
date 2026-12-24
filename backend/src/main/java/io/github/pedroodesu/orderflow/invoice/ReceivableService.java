package io.github.pedroodesu.orderflow.invoice;

import java.math.BigDecimal;
import java.sql.SQLException;

import io.github.pedroodesu.orderflow.audit.AuditService;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Accounts receivable operations. The rules live in the database. */
@Service
public class ReceivableService {

    private final ReceivableRepository repository;
    private final AuditService audit;

    public ReceivableService(ReceivableRepository repository, AuditService audit) {
        this.repository = repository;
        this.audit = audit;
    }

    /** Applies a payment and turns the database errors into HTTP statuses. */
    @Transactional
    public String applyPayment(String invoiceNumber, BigDecimal amount) {
        try {
            String status = repository.applyPayment(invoiceNumber, amount);
            audit.record("PAYMENT_RECEIVED", "INVOICE", invoiceNumber,
                    "Amount " + amount + ", invoice " + status);
            return status;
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
