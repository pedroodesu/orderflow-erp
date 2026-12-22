package io.github.pedroodesu.orderflow.product;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view of product stock. */
@Tag(name = "Products", description = "Product stock")
@RestController
public class ProductController {

    private static final String FIND_ALL = """
            SELECT sku,
                   name,
                   stock_quantity,
                   reserved_quantity,
                   stock_quantity - reserved_quantity AS available_quantity
              FROM products
             ORDER BY sku
            """;

    private final JdbcClient jdbc;

    public ProductController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Operation(summary = "Shows stock, reserved and available quantity")
    @GetMapping("/api/products")
    public List<ProductStock> list() {
        return jdbc.sql(FIND_ALL).query(ProductStock.class).list();
    }
}
