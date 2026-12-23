package io.github.pedroodesu.orderflow.auth;

import jakarta.validation.constraints.NotBlank;

/** Credentials sent to log in. */
public record LoginRequest(@NotBlank String username, @NotBlank String password) {
}
