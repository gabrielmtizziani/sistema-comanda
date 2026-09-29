package com.goup.comandas.shared.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    public AuditService(JdbcTemplate jdbc, ObjectMapper mapper) { this.jdbc=jdbc; this.mapper=mapper; }
    public void record(UUID tenantId, UUID userId, String action, String entityType, UUID entityId,
                       Map<String, ?> before, Map<String, ?> after) {
        jdbc.update("""
            INSERT INTO audit_logs (id, tenant_id, user_id, action, entity_type, entity_id,
                                    old_value, new_value, created_at)
            VALUES (?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?)
            """, UUID.randomUUID(), tenantId, userId, action, entityType, entityId,
                before == null ? null : mapper.writeValueAsString(before),
                after == null ? null : mapper.writeValueAsString(after), OffsetDateTime.now(ZoneOffset.UTC));
    }
}
