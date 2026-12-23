package io.github.pedroodesu.orderflow.auth;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import io.github.pedroodesu.orderflow.config.SecurityProperties;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Creates the signed tokens that prove who the user is and which role they have. */
@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final SecurityProperties properties;

    public TokenService(JwtEncoder encoder, SecurityProperties properties) {
        this.encoder = encoder;
        this.properties = properties;
    }

    public TokenResponse issue(String username, String role) {
        Instant now = Instant.now();
        long ttl = properties.tokenTtlMinutes();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("orderflow-erp")
                .subject(username)
                .issuedAt(now)
                .expiresAt(now.plus(ttl, ChronoUnit.MINUTES))
                .claim("roles", List.of(role))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", ttl * 60);
    }
}
