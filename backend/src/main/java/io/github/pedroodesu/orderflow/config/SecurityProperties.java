package io.github.pedroodesu.orderflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Security settings read from the application properties. */
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
        String jwtSecret,
        @DefaultValue("60") long tokenTtlMinutes) {
}
