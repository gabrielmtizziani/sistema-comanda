package com.goup.comandas.cash.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.cash.dto.CashDto;
import com.goup.comandas.cash.service.CashRegisterService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import java.util.List;
import java.util.UUID;

@Validated @RestController @RequestMapping("/api/v1/cash-register")
public class CashRegisterController {
    private final CashRegisterService service;
    public CashRegisterController(CashRegisterService service) { this.service=service; }
    @GetMapping("/current") public CashDto.Register current(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.current(user.tenantId());
    }
    @GetMapping("/history") public List<CashDto.Register> history(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.history(user.tenantId());
    }
    @GetMapping("/history/page") public Page<CashDto.Register> historyPage(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.history(user.tenantId(), page, size);
    }
    @GetMapping("/history/{id}")
    public CashDto.Register historyDetail(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.historyDetail(user.tenantId(), id);
    }
    @PostMapping("/open") @ResponseStatus(HttpStatus.CREATED)
    public CashDto.Register open(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody CashDto.Open request) {
        return service.open(user.tenantId(), user.userId(), request);
    }
    @PostMapping("/supply") @PreAuthorize("hasRole('ADMIN')")
    public CashDto.Register supply(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody CashDto.Move request) {
        return service.supply(user.tenantId(), user.userId(), request);
    }
    @PostMapping("/withdrawal") @PreAuthorize("hasRole('ADMIN')")
    public CashDto.Register withdrawal(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody CashDto.Move request) {
        return service.withdrawal(user.tenantId(), user.userId(), request);
    }
    @PostMapping("/close")
    public CashDto.Register close(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody CashDto.Close request) {
        return service.close(user.tenantId(), user.userId(), request);
    }
}
