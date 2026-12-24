package io.github.pedroodesu.orderflow.audit;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Writes the audit trail. Calls made inside a transaction are saved, or undone,
 * together with the business change they describe.
 */
@Service
public class AuditService {

    private static final String INSERT = """
            INSERT INTO audit_log (username, action, entity_type, entity_id, detail)
            VALUES (:username, :action, :entityType, :entityId, :detail)
            """;

    private final JdbcClient jdbc;

    public AuditService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Records an action done by the user who is logged in for the current request. */
    public void record(String action, String entityType, String entityId, String detail) {
        recordAs(currentUsername(), action, entityType, entityId, detail);
    }

    /** Records an action for a given user, such as a login, when nobody is logged in yet. */
    public void recordAs(String username, String action, String entityType,
                         String entityId, String detail) {
        // Values are cut to the column sizes: a long input must never break the action
        jdbc.sql(INSERT)
                .param("username", cut(username, 50))
                .param("action", cut(action, 30))
                .param("entityType", cut(entityType, 30))
                .param("entityId", cut(entityId, 50))
                .param("detail", cut(detail, 200))
                .update();
    }

    private static String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null ? authentication.getName() : "system";
    }

    private static String cut(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() > max ? value.substring(0, max) : value;
    }
}
