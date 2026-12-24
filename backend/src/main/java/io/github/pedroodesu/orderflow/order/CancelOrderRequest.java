package io.github.pedroodesu.orderflow.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Why an order is being cancelled. It is kept in the audit trail. */
public record CancelOrderRequest(@NotBlank @Size(max = 180) String reason) {
}
