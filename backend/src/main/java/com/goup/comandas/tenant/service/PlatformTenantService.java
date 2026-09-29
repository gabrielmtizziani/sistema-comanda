package com.goup.comandas.tenant.service;

import com.goup.comandas.auth.repository.RefreshTokenRepository;
import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.shared.service.AuditService;
import com.goup.comandas.tenant.dto.PlatformPasswordRequest;
import com.goup.comandas.tenant.dto.PlatformTenantRequest;
import com.goup.comandas.tenant.dto.PlatformTenantResponse;
import com.goup.comandas.tenant.entity.Tenant;
import com.goup.comandas.tenant.repository.TenantRepository;
import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.entity.UserRole;
import com.goup.comandas.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class PlatformTenantService {
    public static final String PLATFORM_SLUG = "goup-platform";

    private final TenantRepository tenants;
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwords;
    private final AuditService audit;

    public PlatformTenantService(TenantRepository tenants, UserRepository users,
                                 RefreshTokenRepository refreshTokens, PasswordEncoder passwords, AuditService audit) {
        this.tenants = tenants;
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwords = passwords;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<PlatformTenantResponse> list(int page, int size) {
        return tenants.findAllBySlugNot(PLATFORM_SLUG, PageRequest.of(page, size, Sort.by("createdAt").descending()))
                .map(this::response);
    }

    @Transactional(readOnly = true)
    public PlatformTenantResponse get(UUID id) {
        return response(require(id));
    }

    @Transactional
    public PlatformTenantResponse create(UUID actorId, PlatformTenantRequest request) {
        if (PLATFORM_SLUG.equals(request.slug()) || tenants.findBySlug(request.slug()).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, "TENANT_SLUG_EXISTS", "Identificador de estabelecimento já está em uso.");
        }
        if (users.existsByEmailIgnoreCase(request.adminEmail().trim())) {
            throw new BusinessException(HttpStatus.CONFLICT, "USER_EMAIL_EXISTS", "Este e-mail já está em uso.");
        }
        Tenant tenant = tenants.saveAndFlush(Tenant.create(request.name(), request.slug()));
        User admin = users.saveAndFlush(User.create(tenant, request.adminName(), request.adminEmail(),
                passwords.encode(request.adminPassword()), UserRole.ADMIN));
        audit.record(tenant.getId(), actorId, "TENANT_CREATED", "TENANT", tenant.getId(), null,
                Map.of("name", tenant.getName(), "slug", tenant.getSlug(), "adminId", admin.getId().toString()));
        return PlatformTenantResponse.from(tenant, admin);
    }

    @Transactional
    public PlatformTenantResponse status(UUID actorId, UUID id, boolean active) {
        Tenant tenant = tenants.findLockedById(id).filter(value -> !PLATFORM_SLUG.equals(value.getSlug()))
                .orElseThrow(this::notFound);
        boolean before = tenant.isActive();
        tenant.setActive(active);
        if (!active && before) {
            users.invalidateSessionsForTenant(id);
            refreshTokens.revokeAllForTenant(id, Instant.now());
        }
        audit.record(id, actorId, active ? "TENANT_ACTIVATED" : "TENANT_BLOCKED", "TENANT", id,
                Map.of("active", before), Map.of("active", active));
        return response(tenant);
    }

    @Transactional
    public void resetAdminPassword(UUID actorId, UUID tenantId, UUID adminId, PlatformPasswordRequest request) {
        require(tenantId);
        User admin = users.findLockedByIdAndTenant_Id(adminId, tenantId)
                .filter(value -> value.getRole() == UserRole.ADMIN)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "ADMIN_NOT_FOUND", "Administrador não encontrado."));
        admin.update(admin.getName(), admin.getEmail(), admin.getRole(), passwords.encode(request.password()));
        refreshTokens.revokeAllForUser(adminId, Instant.now());
        audit.record(tenantId, actorId, "ADMIN_PASSWORD_RESET", "USER", adminId, null, Map.of("passwordReset", true));
    }

    private PlatformTenantResponse response(Tenant tenant) {
        User admin = users.findFirstByTenant_IdAndRoleAndActiveTrueOrderByCreatedAtAsc(tenant.getId(), UserRole.ADMIN)
                .orElseGet(() -> users.findFirstByTenant_IdAndRoleOrderByCreatedAtAsc(tenant.getId(), UserRole.ADMIN)
                        .orElse(null));
        return PlatformTenantResponse.from(tenant, admin);
    }

    private Tenant require(UUID id) {
        return tenants.findById(id).filter(value -> !PLATFORM_SLUG.equals(value.getSlug())).orElseThrow(this::notFound);
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "TENANT_NOT_FOUND", "Estabelecimento não encontrado.");
    }
}
