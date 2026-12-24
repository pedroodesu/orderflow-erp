package io.github.pedroodesu.orderflow.audit;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only view of the audit trail, for auditors and administrators. */
@Tag(name = "Audit", description = "Who did what")
@RestController
public class AuditController {

    private static final int MAX_LIMIT = 500;

    private static final String SELECT = """
            SELECT occurred_at, username, action, entity_type, entity_id, detail
              FROM audit_log
            """;

    private final JdbcClient jdbc;

    public AuditController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Operation(summary = "Lists the latest audit events, newest first, with optional filters")
    @GetMapping("/api/audit")
    public List<AuditEvent> list(
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId,
            @RequestParam(defaultValue = "100") int limit) {

        // The filters are added only when present, and values are always bound
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        if (entityType != null && !entityType.isBlank()) {
            sql.append(" AND entity_type = :entityType");
        }
        if (entityId != null && !entityId.isBlank()) {
            sql.append(" AND entity_id = :entityId");
        }
        sql.append(" ORDER BY audit_id DESC FETCH FIRST :limit ROWS ONLY");

        JdbcClient.StatementSpec statement = jdbc.sql(sql.toString())
                .param("limit", Math.max(1, Math.min(limit, MAX_LIMIT)));
        if (entityType != null && !entityType.isBlank()) {
            statement = statement.param("entityType", entityType);
        }
        if (entityId != null && !entityId.isBlank()) {
            statement = statement.param("entityId", entityId);
        }
        return statement
                .query((rs, rowNum) -> new AuditEvent(
                        rs.getTimestamp("occurred_at").toLocalDateTime(),
                        rs.getString("username"),
                        rs.getString("action"),
                        rs.getString("entity_type"),
                        rs.getString("entity_id"),
                        rs.getString("detail")))
                .list();
    }
}
