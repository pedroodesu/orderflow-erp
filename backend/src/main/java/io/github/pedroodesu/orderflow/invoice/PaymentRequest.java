package io.github.pedroodesu.orderflow.invoice;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** A payment received from a customer. */
public record PaymentRequest(
        @NotNull @Positive @Digits(integer = 10, fraction = 2) BigDecimal amount) {
}
