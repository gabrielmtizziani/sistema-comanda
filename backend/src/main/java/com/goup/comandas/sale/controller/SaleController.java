package com.goup.comandas.sale.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.sale.dto.SaleDto;
import com.goup.comandas.sale.entity.PaymentMethod;
import com.goup.comandas.sale.service.SaleHistoryService;
import com.goup.comandas.user.entity.UserRole;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/sales")
public class SaleController {
    private final SaleHistoryService service;
    public SaleController(SaleHistoryService service) { this.service=service; }

    @GetMapping @PreAuthorize("hasRole('ADMIN')")
    public SaleDto.PageResponse<SaleDto.Summary> list(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required=false) String status, @RequestParam(defaultValue="") String search,
            @RequestParam(required=false) PaymentMethod method,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return service.list(user.tenantId(),from,to,status,search,method,page,size);
    }
    @GetMapping("/{id}")
    public SaleDto.Detail detail(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.detail(user.tenantId(),id,user.userId(),user.role()==UserRole.ADMIN);
    }
    @GetMapping("/by-tab/{tabId}")
    public SaleDto.Detail byTab(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID tabId) {
        return service.detailByTab(user.tenantId(),tabId,user.userId(),user.role()==UserRole.ADMIN);
    }
    @PostMapping("/{id}/cancel") @PreAuthorize("hasRole('ADMIN')")
    public SaleDto.Detail cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                 @Valid @RequestBody SaleDto.Cancel request) {
        return service.cancel(user.tenantId(),id,user.userId(),request);
    }
}
