package io.github.pedroodesu.orderflow.order;

import java.util.List;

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

    private final JdbcClient jdbc;

    public OrderRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<OrderSummary> findAll() {
        return jdbc.sql(FIND_ALL).query(OrderSummary.class).list();
    }
}
