package com.goup.comandas.tenant.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.tenant.dto.PlatformPasswordRequest;
import com.goup.comandas.tenant.dto.PlatformStatusRequest;
import com.goup.comandas.tenant.dto.PlatformTenantRequest;
import com.goup.comandas.tenant.dto.PlatformTenantResponse;
import com.goup.comandas.tenant.service.PlatformTenantService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/platform/tenants")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class PlatformTenantController {
    private final PlatformTenantService service;
    public PlatformTenantController(PlatformTenantService service) { this.service = service; }

    @GetMapping
    public Page<PlatformTenantResponse> list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                             @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(page, size);
    }

    @GetMapping("/{id}")
    public PlatformTenantResponse get(@PathVariable UUID id) { return service.get(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlatformTenantResponse create(@AuthenticationPrincipal AuthenticatedUser actor,
                                         @Valid @RequestBody PlatformTenantRequest request) {
        return service.create(actor.userId(), request);
    }

    @PatchMapping("/{id}/status")
    public PlatformTenantResponse status(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable UUID id,
                                         @Valid @RequestBody PlatformStatusRequest request) {
        return service.status(actor.userId(), id, request.active());
    }

    @PatchMapping("/{id}/admins/{adminId}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetAdminPassword(@AuthenticationPrincipal AuthenticatedUser actor,
                                   @PathVariable UUID id, @PathVariable UUID adminId,
                                   @Valid @RequestBody PlatformPasswordRequest request) {
        service.resetAdminPassword(actor.userId(), id, adminId, request);
    }
}
