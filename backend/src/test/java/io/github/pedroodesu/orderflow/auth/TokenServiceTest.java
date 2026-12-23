package io.github.pedroodesu.orderflow.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import io.github.pedroodesu.orderflow.config.SecurityProperties;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Plain unit test: no Spring context and no database. */
class TokenServiceTest {

    @Test
    void issuesATokenWithTheUserAndTheRole() {
        SecretKey key = new SecretKeySpec(
                "a-test-secret-with-more-than-32-chars".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        TokenService service = new TokenService(
                new NimbusJwtEncoder(new ImmutableSecret<>(key)),
                new SecurityProperties("unused", 30));

        TokenResponse response = service.issue("finance", "FINANCE");

        Jwt jwt = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build()
                .decode(response.token());
        assertEquals("finance", jwt.getSubject());
        assertEquals(List.of("FINANCE"), jwt.getClaimAsStringList("roles"));
        assertTrue(jwt.getExpiresAt().isAfter(Instant.now()));
        assertEquals(1800, response.expiresInSeconds());
    }
}
