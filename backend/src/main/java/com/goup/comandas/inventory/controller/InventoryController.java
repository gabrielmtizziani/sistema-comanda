package com.goup.comandas.inventory.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.inventory.dto.InventoryDto;
import com.goup.comandas.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
@PreAuthorize("hasRole('ADMIN')")
public class InventoryController {
    private final InventoryService service;
    public InventoryController(InventoryService service) { this.service = service; }
    @GetMapping public InventoryDto.PageResponse<InventoryDto.Stock> list(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue="false") boolean lowStock, @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size) { return service.list(user.tenantId(), lowStock, page, size); }
    @GetMapping("/movements") public InventoryDto.PageResponse<InventoryDto.Movement> history(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required=false) UUID productId, @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size) { return service.history(user.tenantId(), productId, page, size); }
    @PostMapping("/entries") @ResponseStatus(HttpStatus.CREATED)
    public InventoryDto.Movement entry(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody InventoryDto.Entry request) {
        return service.entry(user.tenantId(), user.userId(), request);
    }
    @PostMapping("/adjustments") @ResponseStatus(HttpStatus.CREATED)
    public InventoryDto.Movement adjustment(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody InventoryDto.Adjustment request) {
        return service.adjustment(user.tenantId(), user.userId(), request);
    }
}
