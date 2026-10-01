package com.goup.comandas.product.service;

import com.goup.comandas.category.entity.Category;
import com.goup.comandas.category.repository.CategoryRepository;
import com.goup.comandas.inventory.entity.InventoryMovement;
import com.goup.comandas.inventory.repository.InventoryMovementRepository;
import com.goup.comandas.product.dto.*;
import com.goup.comandas.product.entity.Product;
import com.goup.comandas.product.repository.ProductRepository;
import com.goup.comandas.shared.exception.BusinessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class ProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final InventoryMovementRepository movements;

    public ProductService(ProductRepository products, CategoryRepository categories, InventoryMovementRepository movements) {
        this.products = products;
        this.categories = categories;
        this.movements = movements;
    }

    @Transactional(readOnly = true)
    public ProductPageResponse list(UUID tenantId, String search, UUID categoryId, Boolean active,
                                    boolean lowStock, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION", "Paginação inválida.");
        }
        String term = search == null || search.isBlank() ? "" : search.trim();
        if (term.length() > 120) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_SEARCH", "Busca muito longa.");
        }
        return ProductPageResponse.from(products.search(tenantId, term, categoryId, active, lowStock,
                PageRequest.of(page, size, Sort.by("name").ascending().and(Sort.by("id").ascending()))));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(UUID tenantId, UUID id) { return ProductResponse.from(require(tenantId, id)); }

    @Transactional
    public ProductResponse create(UUID tenantId, UUID userId, ProductCreateRequest request) {
        Category category = requireActiveCategory(tenantId, request.categoryId());
        checkName(tenantId, request.name(), null);
        checkSku(tenantId, request.sku(), null);
        BigDecimal initial = request.initialStock() == null ? BigDecimal.ZERO : request.initialStock();
        if (!request.trackStock() && initial.signum() > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "STOCK_TRACKING_REQUIRED", "Ative o controle de estoque para informar estoque inicial.");
        }
        Product product = new Product(tenantId, category);
        product.update(category, request.name(), request.description(), request.sku(), request.salePrice(),
                request.costPrice(), request.unit(), request.trackStock(), request.minimumStock());
        product.setInitialStock(initial);
        products.saveAndFlush(product);
        if (initial.signum() > 0) {
            movements.save(InventoryMovement.initial(tenantId, product.getId(), userId, initial));
        }
        return ProductResponse.from(product);
    }

    @Transactional
    public ProductResponse update(UUID tenantId, UUID id, ProductUpdateRequest request) {
        Product product = require(tenantId, id);
        Category category = product.getCategory().getId().equals(request.categoryId())
                ? product.getCategory() : requireActiveCategory(tenantId, request.categoryId());
        checkName(tenantId, request.name(), id);
        checkSku(tenantId, request.sku(), id);
        product.update(category, request.name(), request.description(), request.sku(), request.salePrice(),
                request.costPrice(), request.unit(), request.trackStock(), request.minimumStock());
        return ProductResponse.from(products.saveAndFlush(product));
    }

    @Transactional
    public ProductResponse status(UUID tenantId, UUID id, boolean active) {
        Product product = require(tenantId, id);
        product.setActive(active);
        return ProductResponse.from(products.save(product));
    }

    private Product require(UUID tenantId, UUID id) {
        return products.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Produto não encontrado."));
    }

    private Category requireActiveCategory(UUID tenantId, UUID id) {
        Category category = categories.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Categoria não encontrada."));
        if (!category.isActive()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "CATEGORY_INACTIVE", "Selecione uma categoria ativa.");
        }
        return category;
    }

    private void checkSku(UUID tenantId, String sku, UUID id) {
        if (sku == null || sku.isBlank()) return;
        boolean exists = id == null ? products.existsByTenantIdAndSkuIgnoreCase(tenantId, sku.trim())
                : products.existsByTenantIdAndSkuIgnoreCaseAndIdNot(tenantId, sku.trim(), id);
        if (exists) throw new BusinessException(HttpStatus.CONFLICT, "SKU_EXISTS", "SKU já cadastrado neste estabelecimento.");
    }

    private void checkName(UUID tenantId, String name, UUID id) {
        String normalizedName = name.trim();
        boolean exists = id == null ? products.existsByTenantIdAndNameIgnoreCase(tenantId, normalizedName)
                : products.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, normalizedName, id);
        if (exists) throw new BusinessException(HttpStatus.CONFLICT, "PRODUCT_NAME_EXISTS", "Já existe um produto com esse nome.");
    }
}
