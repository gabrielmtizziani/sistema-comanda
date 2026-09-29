package com.goup.comandas.user.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.user.dto.StaffRequest;
import com.goup.comandas.user.dto.StaffResponse;
import com.goup.comandas.user.dto.StaffStatusRequest;
import com.goup.comandas.user.service.StaffService;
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
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('ADMIN')")
public class StaffController {
    private final StaffService service;
    public StaffController(StaffService service) { this.service = service; }

    @GetMapping
    public Page<StaffResponse> list(@AuthenticationPrincipal AuthenticatedUser actor,
                                    @RequestParam(defaultValue = "0") @Min(0) int page,
                                    @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(actor.tenantId(), page, size);
    }

    @GetMapping("/{id}")
    public StaffResponse get(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable UUID id) {
        return service.get(actor.tenantId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse create(@AuthenticationPrincipal AuthenticatedUser actor, @Valid @RequestBody StaffRequest request) {
        return service.create(actor.tenantId(), actor.userId(), request);
    }

    @PutMapping("/{id}")
    public StaffResponse update(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable UUID id,
                                @Valid @RequestBody StaffRequest request) {
        return service.update(actor.tenantId(), actor.userId(), id, request);
    }

    @PatchMapping("/{id}/status")
    public StaffResponse status(@AuthenticationPrincipal AuthenticatedUser actor, @PathVariable UUID id,
                                @Valid @RequestBody StaffStatusRequest request) {
        return service.status(actor.tenantId(), actor.userId(), id, request.active());
    }
}
