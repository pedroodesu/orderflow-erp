package io.github.pedroodesu.orderflow.product;

/** Stock position of a product. */
public record ProductStock(
        String sku,
        String name,
        int stockQuantity,
        int reservedQuantity,
        int availableQuantity) {
}
