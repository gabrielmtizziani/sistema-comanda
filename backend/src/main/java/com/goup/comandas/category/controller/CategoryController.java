package com.goup.comandas.category.controller;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.category.dto.CategoryRequest;
import com.goup.comandas.category.dto.CategoryResponse;
import com.goup.comandas.category.dto.CategoryStatusRequest;
import com.goup.comandas.category.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {
    private final CategoryService service;
    public CategoryController(CategoryService service) { this.service = service; }

    @GetMapping
    public List<CategoryResponse> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return service.list(user.tenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryResponse create(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody CategoryRequest request) {
        return service.create(user.tenantId(), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryResponse update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id, @Valid @RequestBody CategoryRequest request) {
        return service.update(user.tenantId(), id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryResponse status(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id, @Valid @RequestBody CategoryStatusRequest request) {
        return service.status(user.tenantId(), id, request.active());
    }
}
