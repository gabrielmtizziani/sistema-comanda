package com.goup.comandas.report.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.report.dto.ReportDto;
import com.goup.comandas.report.service.ReportingService;
import com.goup.comandas.user.entity.UserRole;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;

@RestController
public class ReportingController {
    private final ReportingService service;
    public ReportingController(ReportingService service) { this.service=service; }
    @GetMapping("/api/v1/dashboard")
    public ReportDto.Dashboard dashboard(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.dashboard(user.tenantId(),user.role()==UserRole.ADMIN);
    }
    @GetMapping("/api/v1/reports/sales-summary") @PreAuthorize("hasRole('ADMIN')")
    public ReportDto.SalesSummary salesSummary(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.salesSummary(user.tenantId(),from,to);
    }
    @GetMapping("/api/v1/reports/top-products") @PreAuthorize("hasRole('ADMIN')")
    public ReportDto.TopProducts topProducts(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.topProducts(user.tenantId(),from,to);
    }
    @GetMapping("/api/v1/reports/payment-methods") @PreAuthorize("hasRole('ADMIN')")
    public ReportDto.PaymentMethods paymentMethods(@AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.paymentMethods(user.tenantId(),from,to);
    }
}
