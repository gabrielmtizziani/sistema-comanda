package com.goup.comandas.category.service;

import com.goup.comandas.category.dto.CategoryRequest;
import com.goup.comandas.category.dto.CategoryResponse;
import com.goup.comandas.category.entity.Category;
import com.goup.comandas.category.repository.CategoryRepository;
import com.goup.comandas.shared.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CategoryService {
    private final CategoryRepository repository;

    public CategoryService(CategoryRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(UUID tenantId) {
        return repository.findAllByTenantIdOrderByDisplayOrderAscNameAsc(tenantId).stream().map(CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryResponse create(UUID tenantId, CategoryRequest request) {
        String name = request.name().trim();
        if (repository.existsByTenantIdAndNameIgnoreCase(tenantId, name)) throw duplicate();
        return CategoryResponse.from(repository.save(new Category(tenantId, name, request.displayOrder())));
    }

    @Transactional
    public CategoryResponse update(UUID tenantId, UUID id, CategoryRequest request) {
        Category category = require(tenantId, id);
        String name = request.name().trim();
        if (repository.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, name, id)) throw duplicate();
        category.update(name, request.displayOrder());
        return CategoryResponse.from(repository.save(category));
    }

    @Transactional
    public CategoryResponse status(UUID tenantId, UUID id, boolean active) {
        Category category = require(tenantId, id);
        category.setActive(active);
        return CategoryResponse.from(repository.save(category));
    }

    private Category require(UUID tenantId, UUID id) {
        return repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Categoria não encontrada."));
    }

    private BusinessException duplicate() {
        return new BusinessException(HttpStatus.CONFLICT, "CATEGORY_NAME_EXISTS", "Já existe uma categoria com esse nome.");
    }
}
