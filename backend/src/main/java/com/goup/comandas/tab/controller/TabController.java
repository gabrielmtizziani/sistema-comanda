package com.goup.comandas.tab.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.tab.dto.TabDto;
import com.goup.comandas.tab.entity.TabStatus;
import com.goup.comandas.tab.service.TabService;
import com.goup.comandas.sale.dto.CloseTabDto;
import com.goup.comandas.sale.service.SaleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tabs")
public class TabController {
    private final TabService service;
    private final SaleService sales;
    public TabController(TabService service, SaleService sales) { this.service = service; this.sales = sales; }
    @GetMapping public TabDto.PageResponse list(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) TabStatus status, @RequestParam(required = false) UUID tableId,
            @RequestParam(required = false) String search, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(user.tenantId(), status, tableId, search, page, size);
    }
    @GetMapping("/{id}") public TabDto.Response get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.get(user.tenantId(), id);
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public TabDto.Response open(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody TabDto.Create request) {
        return service.open(user.tenantId(), user.userId(), request);
    }
    @PostMapping("/{id}/items") @ResponseStatus(HttpStatus.CREATED)
    public TabDto.Response addItem(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                   @Valid @RequestBody TabDto.AddItem request) {
        return service.addItem(user.tenantId(), id, user.userId(), request);
    }
    @PatchMapping("/{id}/items/{itemId}")
    public TabDto.Response updateItem(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                      @PathVariable UUID itemId, @Valid @RequestBody TabDto.UpdateItem request) {
        return service.updateItem(user.tenantId(), id, itemId, request);
    }
    @PostMapping("/{id}/items/{itemId}/cancel")
    public TabDto.Response cancelItem(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                      @PathVariable UUID itemId, @Valid @RequestBody TabDto.Cancel request) {
        return service.cancelItem(user.tenantId(), id, itemId, user.userId(), request);
    }
    @PostMapping("/{id}/discount") @PreAuthorize("hasRole('ADMIN')")
    public TabDto.Response discount(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                    @Valid @RequestBody TabDto.Discount request) {
        return service.discount(user.tenantId(), id, user.userId(), request);
    }
    @PostMapping("/{id}/transfer-table")
    public TabDto.Response transfer(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                    @Valid @RequestBody TabDto.Transfer request) {
        return service.transfer(user.tenantId(), id, request);
    }
    @PostMapping("/{id}/wait-payment")
    public TabDto.Response waitPayment(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.waitPayment(user.tenantId(), id);
    }
    @PostMapping("/{id}/reopen")
    public TabDto.Response reopen(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.reopen(user.tenantId(), id);
    }
    @PostMapping("/{id}/cancel") @PreAuthorize("hasRole('ADMIN')")
    public TabDto.Response cancelTab(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                     @Valid @RequestBody TabDto.Cancel request) {
        return service.cancelTab(user.tenantId(), id, user.userId(), request);
    }
    @PostMapping("/{id}/close")
    public CloseTabDto.Response close(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                      @RequestHeader("Idempotency-Key") String key,
                                      @Valid @RequestBody CloseTabDto.Request request) {
        return sales.close(user.tenantId(), id, user.userId(), key, request);
    }
}
