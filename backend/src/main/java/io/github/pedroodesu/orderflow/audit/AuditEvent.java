package io.github.pedroodesu.orderflow.audit;

import java.time.LocalDateTime;

/** One row of the audit trail. */
public record AuditEvent(
        LocalDateTime occurredAt,
        String username,
        String action,
        String entityType,
        String entityId,
        String detail) {
}
