package io.github.pedroodesu.orderflow.order;

import java.sql.SQLException;
import java.util.function.Function;

import io.github.pedroodesu.orderflow.audit.AuditService;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Business operations on sales orders. */
@Service
public class OrderService {

    private final OrderRepository repository;
    private final AuditService audit;

    public OrderService(OrderRepository repository, AuditService audit) {
        this.repository = repository;
        this.audit = audit;
    }

    /** Saves header and lines together: any failure rolls everything back. */
    @Transactional
    public String create(NewOrderRequest request) {
        String orderNumber = repository.nextOrderNumber();

        if (repository.insertOrder(orderNumber, request.customerCode()) == 0) {
            throw badRequest("Unknown or inactive customer: " + request.customerCode());
        }

        int lineNumber = 1;
        for (NewOrderRequest.Line line : request.lines()) {
            if (repository.insertLine(orderNumber, lineNumber++, line) == 0) {
                throw badRequest("Unknown or inactive product: " + line.sku());
            }
        }
        audit.record("ORDER_CREATE", "ORDER", orderNumber,
                "Customer " + request.customerCode() + ", " + request.lines().size() + " line(s)");
        return orderNumber;
    }

    /** The rule lives in the database; here its errors become HTTP statuses. */
    @Transactional
    public String book(String orderNumber) {
        return audited("ORDER_BOOK", callRule(repository::book, orderNumber, "booked"), orderNumber);
    }

    @Transactional
    public String ship(String orderNumber) {
        return audited("ORDER_SHIP", callRule(repository::ship, orderNumber, "shipped"), orderNumber);
    }

    @Transactional
    public String invoice(String orderNumber) {
        return audited("ORDER_INVOICE", callRule(repository::invoice, orderNumber, "invoiced"), orderNumber);
    }

    @Transactional
    public String cancel(String orderNumber, String reason) {
        String status = callRule(repository::cancel, orderNumber, "cancelled");
        audit.record("ORDER_CANCEL", "ORDER", orderNumber, "Reason: " + reason.strip());
        return status;
    }

    // Runs only when the rule succeeded; a failure leaves no audit row for the action
    private String audited(String action, String status, String orderNumber) {
        audit.record(action, "ORDER", orderNumber, "Result: " + status);
        return status;
    }

    private String callRule(Function<String, String> rule, String orderNumber, String action) {
        try {
            return rule.apply(orderNumber);
        } catch (DataAccessException e) {
            int code = sqlErrorCode(e);
            if (code == 20001) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found");
            }
            if (code == 20002) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Order cannot be " + action);
            }
            throw e;
        }
    }

    // The Oracle driver wraps its own exception inside the SQLException,
    // so the cause chain is searched instead of reading only the last cause
    private static int sqlErrorCode(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql) {
                return sql.getErrorCode();
            }
        }
        return 0;
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
