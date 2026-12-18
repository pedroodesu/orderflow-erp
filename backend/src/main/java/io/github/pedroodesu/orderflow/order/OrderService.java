package io.github.pedroodesu.orderflow.order;

import java.sql.SQLException;
import java.util.function.Function;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Business operations on sales orders. */
@Service
public class OrderService {

    private final OrderRepository repository;

    public OrderService(OrderRepository repository) {
        this.repository = repository;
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
        return orderNumber;
    }

    /** The rule lives in the database; here its errors become HTTP statuses. */
    @Transactional
    public String book(String orderNumber) {
        return callRule(repository::book, orderNumber, "booked");
    }

    @Transactional
    public String ship(String orderNumber) {
        return callRule(repository::ship, orderNumber, "shipped");
    }

    @Transactional
    public String invoice(String orderNumber) {
        return callRule(repository::invoice, orderNumber, "invoiced");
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
