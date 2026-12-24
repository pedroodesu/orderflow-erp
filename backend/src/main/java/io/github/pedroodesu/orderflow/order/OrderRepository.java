package io.github.pedroodesu.orderflow.order;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Types;
import java.util.List;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Database access for sales orders, written in plain SQL. */
@Repository
public class OrderRepository {

    // LEFT JOIN keeps orders that do not have lines yet
    private static final String FIND_ALL = """
            SELECT o.order_number,
                   c.name AS customer_name,
                   o.status,
                   o.order_date,
                   NVL(SUM(l.quantity * l.unit_price), 0) AS total_amount
              FROM sales_orders o
              JOIN customers c ON c.customer_id = o.customer_id
              LEFT JOIN sales_order_lines l ON l.order_id = o.order_id
             GROUP BY o.order_number, c.name, o.status, o.order_date
             ORDER BY o.order_number
            """;

    // Inserts nothing when the customer does not exist or is inactive
    private static final String INSERT_ORDER = """
            INSERT INTO sales_orders (order_number, customer_id)
            SELECT :orderNumber, customer_id
              FROM customers
             WHERE customer_code = :customerCode
               AND is_active = 'Y'
            """;

    // The unit price is copied from the product, never taken from the client
    private static final String INSERT_LINE = """
            INSERT INTO sales_order_lines
                   (order_id, line_number, product_id, quantity, unit_price)
            SELECT o.order_id, :lineNumber, p.product_id, :quantity, p.unit_price
              FROM sales_orders o
             CROSS JOIN products p
             WHERE o.order_number = :orderNumber
               AND p.sku = :sku
               AND p.is_active = 'Y'
            """;

    private final JdbcClient jdbc;

    private final JdbcTemplate jdbcTemplate;

    public OrderRepository(JdbcClient jdbc, JdbcTemplate jdbcTemplate) {
        this.jdbc = jdbc;
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Calls the PL/SQL booking rules (credit and stock) and returns the new status. */
    public String book(String orderNumber) {
        return callOrderApi("book_order", orderNumber);
    }

    /** Ships a booked order and returns the new status. */
    public String ship(String orderNumber) {
        return callOrderApi("ship_order", orderNumber);
    }

    /** Invoices a shipped order and returns the new status. */
    public String invoice(String orderNumber) {
        return callOrderApi("invoice_order", orderNumber);
    }

    /** Cancels an order that has not shipped and returns the new status. */
    public String cancel(String orderNumber) {
        return callOrderApi("cancel_order", orderNumber);
    }

    // Only fixed procedure names from this class are used here, never user input
    private String callOrderApi(String procedure, String orderNumber) {
        return jdbcTemplate.execute((ConnectionCallback<String>) (Connection connection) -> {
            try (CallableStatement call = connection.prepareCall("{call order_api." + procedure + "(?, ?)}")) {
                call.setString(1, orderNumber);
                call.registerOutParameter(2, Types.VARCHAR);
                call.execute();
                return call.getString(2);
            }
        });
    }

    public List<OrderSummary> findAll() {
        return jdbc.sql(FIND_ALL).query(OrderSummary.class).list();
    }

    public String nextOrderNumber() {
        return jdbc.sql("SELECT 'SO-' || sales_order_number_seq.NEXTVAL FROM dual")
                .query(String.class)
                .single();
    }

    public int insertOrder(String orderNumber, String customerCode) {
        return jdbc.sql(INSERT_ORDER)
                .param("orderNumber", orderNumber)
                .param("customerCode", customerCode)
                .update();
    }

    public int insertLine(String orderNumber, int lineNumber, NewOrderRequest.Line line) {
        return jdbc.sql(INSERT_LINE)
                .param("orderNumber", orderNumber)
                .param("lineNumber", lineNumber)
                .param("sku", line.sku())
                .param("quantity", line.quantity())
                .update();
    }
}
