package io.github.pedroodesu.orderflow.order;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Data needed to create a sales order. Prices always come from the database. */
public record NewOrderRequest(
        @NotBlank String customerCode,
        @NotEmpty List<@NotNull @Valid Line> lines) {

    public record Line(
            @NotBlank String sku,
            @NotNull @Positive @Max(1_000_000) Integer quantity) {
    }
}
