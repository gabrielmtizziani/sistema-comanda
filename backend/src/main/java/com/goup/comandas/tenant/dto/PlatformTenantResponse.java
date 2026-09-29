package com.goup.comandas.tenant.dto;

import com.goup.comandas.tenant.entity.Tenant;
import com.goup.comandas.user.entity.User;
import java.time.Instant;
import java.util.UUID;

public record PlatformTenantResponse(UUID id, String name, String slug, boolean active,
                                     UUID adminId, String adminName, String adminEmail,
                                     Instant createdAt, Instant updatedAt) {
    public static PlatformTenantResponse from(Tenant tenant, User admin) {
        return new PlatformTenantResponse(tenant.getId(), tenant.getName(), tenant.getSlug(), tenant.isActive(),
                admin == null ? null : admin.getId(), admin == null ? null : admin.getName(),
                admin == null ? null : admin.getEmail(), tenant.getCreatedAt(), tenant.getUpdatedAt());
    }
}
