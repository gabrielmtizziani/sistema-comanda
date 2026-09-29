package com.goup.comandas.customer.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.customer.dto.CustomerDto;
import com.goup.comandas.customer.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {
    private final CustomerService service;
    public CustomerController(CustomerService service) { this.service = service; }
    @GetMapping public List<CustomerDto.Response> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.list(user.tenantId());
    }
    @GetMapping("/{id}") public CustomerDto.Response get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.get(user.tenantId(), id);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public CustomerDto.Response create(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody CustomerDto.Request request) {
        return service.create(user.tenantId(), request);
    }
    @PutMapping("/{id}")
    public CustomerDto.Response update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                       @Valid @RequestBody CustomerDto.Request request) {
        return service.update(user.tenantId(), id, request);
    }
    @PatchMapping("/{id}/status") @PreAuthorize("hasRole('ADMIN')")
    public CustomerDto.Response status(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                       @Valid @RequestBody CustomerDto.Status request) {
        return service.status(user.tenantId(), id, request.active());
    }
}
