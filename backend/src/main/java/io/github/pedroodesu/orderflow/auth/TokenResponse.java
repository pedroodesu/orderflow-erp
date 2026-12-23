package io.github.pedroodesu.orderflow.auth;

/** The token returned after a successful login. */
public record TokenResponse(String token, String tokenType, long expiresInSeconds) {
}
