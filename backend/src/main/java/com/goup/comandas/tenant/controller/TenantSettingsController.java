package com.goup.comandas.tenant.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.tenant.dto.TenantSettingsRequest;
import com.goup.comandas.tenant.dto.TenantSettingsResponse;
import com.goup.comandas.tenant.service.TenantSettingsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settings")
public class TenantSettingsController {
    private final TenantSettingsService service;

    public TenantSettingsController(TenantSettingsService service) { this.service = service; }

    @GetMapping
    public TenantSettingsResponse get(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.get(user.tenantId());
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public TenantSettingsResponse update(@AuthenticationPrincipal AuthenticatedUser user,
                                         @Valid @RequestBody TenantSettingsRequest request) {
        return service.update(user.tenantId(), user.userId(), request);
    }
}
