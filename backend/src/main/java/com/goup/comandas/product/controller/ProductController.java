package com.goup.comandas.product.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.product.dto.*;
import com.goup.comandas.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final ProductService service;
    public ProductController(ProductService service) { this.service = service; }

    @GetMapping
    public ProductPageResponse list(@AuthenticationPrincipal AuthenticatedUser user,
                                    @RequestParam(required = false) String search,
                                    @RequestParam(required = false) UUID categoryId,
                                    @RequestParam(required = false) Boolean active,
                                    @RequestParam(defaultValue = "false") boolean lowStock,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        return service.list(user.tenantId(), search, categoryId, active, lowStock, page, size);
    }

    @GetMapping("/{id}")
    public ProductResponse get(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return service.get(user.tenantId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse create(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody ProductCreateRequest request) {
        return service.create(user.tenantId(), user.userId(), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                  @Valid @RequestBody ProductUpdateRequest request) {
        return service.update(user.tenantId(), id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse status(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id,
                                  @Valid @RequestBody ProductStatusRequest request) {
        return service.status(user.tenantId(), id, request.active());
    }
}
