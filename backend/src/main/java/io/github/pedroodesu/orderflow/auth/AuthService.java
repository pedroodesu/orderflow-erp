package io.github.pedroodesu.orderflow.auth;

import io.github.pedroodesu.orderflow.audit.AuditService;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** Checks the credentials of a user and issues a token. */
@Service
public class AuthService {

    private record Account(String passwordHash, String role) {
    }

    private static final String FIND_ACCOUNT = """
            SELECT password_hash, role
              FROM app_users
             WHERE username = :username
               AND enabled = 'Y'
            """;

    private final JdbcClient jdbc;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final AuditService audit;
    // Compared when the user does not exist, so the response time does not reveal it
    private final String dummyHash;

    public AuthService(JdbcClient jdbc, PasswordEncoder encoder, TokenService tokens,
                       AuditService audit) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.tokens = tokens;
        this.audit = audit;
        this.dummyHash = encoder.encode("not-a-real-password");
    }

    public TokenResponse login(String username, String password) {
        Account account = jdbc.sql(FIND_ACCOUNT)
                .param("username", username)
                .query((rs, rowNum) -> new Account(rs.getString("password_hash"), rs.getString("role")))
                .optional()
                .orElse(null);

        boolean matches = encoder.matches(password,
                account != null ? account.passwordHash() : dummyHash);

        // The same answer for an unknown user and a wrong password
        if (account == null || !matches) {
            audit.recordAs(username, "LOGIN_FAILED", "USER", username, "");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        audit.recordAs(username, "LOGIN_SUCCESS", "USER", username, "Role " + account.role());
        return tokens.issue(username, account.role());
    }
}
