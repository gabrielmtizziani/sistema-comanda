package com.goup.comandas.table.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.table.dto.RestaurantTableDto;
import com.goup.comandas.table.service.RestaurantTableService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tables")
public class RestaurantTableController {
    private final RestaurantTableService service;
    public RestaurantTableController(RestaurantTableService service) { this.service = service; }
    @GetMapping public List<RestaurantTableDto.Response> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.list(user.tenantId());
    }
    @GetMapping("/{id}") public RestaurantTableDto.Response get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.get(user.tenantId(), id);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) @PreAuthorize("hasRole('ADMIN')")
    public RestaurantTableDto.Response create(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody RestaurantTableDto.Request request) {
        return service.create(user.tenantId(), request);
    }
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public RestaurantTableDto.Response update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                              @Valid @RequestBody RestaurantTableDto.Request request) {
        return service.update(user.tenantId(), id, request);
    }
    @PatchMapping("/{id}/status") @PreAuthorize("hasRole('ADMIN')")
    public RestaurantTableDto.Response status(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                              @Valid @RequestBody RestaurantTableDto.Status request) {
        return service.status(user.tenantId(), id, request.status());
    }
}
