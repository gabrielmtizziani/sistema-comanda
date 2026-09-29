package com.goup.comandas.user.service;

import com.goup.comandas.auth.repository.RefreshTokenRepository;
import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.shared.service.AuditService;
import com.goup.comandas.tenant.repository.TenantRepository;
import com.goup.comandas.user.dto.StaffRequest;
import com.goup.comandas.user.dto.StaffResponse;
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
public class StaffService {
    private final UserRepository users;
    private final TenantRepository tenants;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwords;
    private final AuditService audit;

    public StaffService(UserRepository users, TenantRepository tenants, RefreshTokenRepository refreshTokens,
                        PasswordEncoder passwords, AuditService audit) {
        this.users = users;
        this.tenants = tenants;
        this.refreshTokens = refreshTokens;
        this.passwords = passwords;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<StaffResponse> list(UUID tenantId, int page, int size) {
        return users.findAllByTenant_Id(tenantId, PageRequest.of(page, size, Sort.by("name").ascending()))
                .map(StaffResponse::from);
    }

    @Transactional(readOnly = true)
    public StaffResponse get(UUID tenantId, UUID id) {
        return StaffResponse.from(require(tenantId, id));
    }

    @Transactional
    public StaffResponse create(UUID tenantId, UUID actorId, StaffRequest request) {
        requireTenantRole(request.role());
        if (request.password() == null || request.password().isBlank()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "PASSWORD_REQUIRED", "Informe uma senha de pelo menos 8 caracteres.");
        }
        ensureEmailAvailable(request.email(), null);
        var tenant = tenants.findById(tenantId).orElseThrow(() -> notFound());
        User user = users.saveAndFlush(User.create(tenant, request.name(), request.email(),
                passwords.encode(request.password()), request.role()));
        if (Boolean.FALSE.equals(request.active())) user.setActive(false);
        audit.record(tenantId, actorId, "USER_CREATED", "USER", user.getId(), null, snapshot(user));
        return StaffResponse.from(user);
    }

    @Transactional
    public StaffResponse update(UUID tenantId, UUID actorId, UUID id, StaffRequest request) {
        requireTenantRole(request.role());
        tenants.findLockedById(tenantId).orElseThrow(() -> notFound());
        User user = requireLocked(tenantId, id);
        if (actorId.equals(id) && (request.role() != UserRole.ADMIN || Boolean.FALSE.equals(request.active()))) {
            throw new BusinessException(HttpStatus.CONFLICT, "SELF_ADMIN_CHANGE", "Você não pode remover seu próprio acesso de administrador.");
        }
        boolean active = request.active() == null ? user.isActive() : request.active();
        guardLastAdmin(tenantId, user, request.role(), active);
        ensureEmailAvailable(request.email(), id);
        Map<String, ?> before = snapshot(user);
        boolean changedCredentials = !user.getEmail().equals(User.normalizeEmail(request.email()))
                || request.password() != null && !request.password().isBlank();
        user.update(request.name(), request.email(), request.role(),
                request.password() == null || request.password().isBlank() ? null : passwords.encode(request.password()));
        user.setActive(active);
        if (changedCredentials || !active || !before.get("role").equals(user.getRole().name())) {
            refreshTokens.revokeAllForUser(id, Instant.now());
        }
        audit.record(tenantId, actorId, "USER_UPDATED", "USER", id, before, snapshot(user));
        return StaffResponse.from(user);
    }

    @Transactional
    public StaffResponse status(UUID tenantId, UUID actorId, UUID id, boolean active) {
        tenants.findLockedById(tenantId).orElseThrow(() -> notFound());
        User user = requireLocked(tenantId, id);
        if (actorId.equals(id) && !active) {
            throw new BusinessException(HttpStatus.CONFLICT, "SELF_ADMIN_CHANGE", "Você não pode desativar sua própria conta.");
        }
        guardLastAdmin(tenantId, user, user.getRole(), active);
        Map<String, ?> before = snapshot(user);
        user.setActive(active);
        if (!active) refreshTokens.revokeAllForUser(id, Instant.now());
        audit.record(tenantId, actorId, "USER_STATUS_CHANGED", "USER", id, before, snapshot(user));
        return StaffResponse.from(user);
    }

    private void guardLastAdmin(UUID tenantId, User user, UserRole nextRole, boolean nextActive) {
        if (user.isActive() && user.getRole() == UserRole.ADMIN && (!nextActive || nextRole != UserRole.ADMIN)
                && users.countByTenant_IdAndRoleAndActiveTrue(tenantId, UserRole.ADMIN) <= 1) {
            throw new BusinessException(HttpStatus.CONFLICT, "LAST_ADMIN", "O estabelecimento precisa manter pelo menos um administrador ativo.");
        }
    }

    private void requireTenantRole(UserRole role) {
        if (role == UserRole.SUPER_ADMIN) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_USER_ROLE", "Essa função é exclusiva da plataforma.");
        }
    }

    private void ensureEmailAvailable(String email, UUID currentId) {
        boolean taken = currentId == null ? users.existsByEmailIgnoreCase(email.trim())
                : users.existsByEmailIgnoreCaseAndIdNot(email.trim(), currentId);
        if (taken) throw new BusinessException(HttpStatus.CONFLICT, "USER_EMAIL_EXISTS", "Este e-mail já está em uso.");
    }

    private User require(UUID tenantId, UUID id) {
        return users.findByIdAndTenant_Id(id, tenantId).orElseThrow(() -> notFound());
    }

    private User requireLocked(UUID tenantId, UUID id) {
        return users.findLockedByIdAndTenant_Id(id, tenantId).orElseThrow(() -> notFound());
    }

    private BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Funcionário não encontrado.");
    }

    private Map<String, ?> snapshot(User user) {
        return Map.of("name", user.getName(), "email", user.getEmail(), "role", user.getRole().name(), "active", user.isActive());
    }
}
