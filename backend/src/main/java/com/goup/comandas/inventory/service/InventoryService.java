package com.goup.comandas.inventory.service;

import com.goup.comandas.inventory.dto.InventoryDto;
import com.goup.comandas.inventory.entity.InventoryMovement;
import com.goup.comandas.inventory.repository.InventoryMovementRepository;
import com.goup.comandas.product.entity.Product;
import com.goup.comandas.product.repository.ProductRepository;
import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.shared.service.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class InventoryService {
    private final ProductRepository products;
    private final InventoryMovementRepository movements;
    private final AuditService audit;
    public InventoryService(ProductRepository products, InventoryMovementRepository movements, AuditService audit) {
        this.products = products; this.movements = movements; this.audit = audit;
    }

    @Transactional(readOnly = true)
    public InventoryDto.PageResponse<InventoryDto.Stock> list(UUID tenantId, boolean lowStock, int page, int size) {
        checkPage(page, size);
        Page<Product> result = products.inventory(tenantId, lowStock, PageRequest.of(page, size, Sort.by("name")));
        return new InventoryDto.PageResponse<>(result.stream().map(InventoryDto.Stock::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public InventoryDto.PageResponse<InventoryDto.Movement> history(UUID tenantId, UUID productId, int page, int size) {
        checkPage(page, size);
        Page<InventoryMovement> result = productId == null
                ? movements.findByTenantIdOrderByCreatedAtDesc(tenantId, PageRequest.of(page, size))
                : movements.findByTenantIdAndProductIdOrderByCreatedAtDesc(tenantId, productId, PageRequest.of(page, size));
        Map<UUID, String> names = products.findAllById(result.stream().map(InventoryMovement::getProductId).distinct().toList())
                .stream().filter(product -> product.getTenantId().equals(tenantId))
                .collect(Collectors.toMap(Product::getId, Product::getName));
        return new InventoryDto.PageResponse<>(result.stream().map(item -> InventoryDto.Movement.from(item, names.getOrDefault(item.getProductId(), "Produto indisponível"))).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public InventoryDto.Movement entry(UUID tenantId, UUID userId, InventoryDto.Entry request) {
        Product product = requireTracked(tenantId, request.productId());
        BigDecimal previous = product.getStockQuantity();
        BigDecimal next = previous.add(request.quantity());
        product.setStockQuantity(next);
        InventoryMovement movement = InventoryMovement.change(tenantId, product.getId(), "ENTRY", request.quantity(),
                previous, next, request.reason().trim(), null, null, userId, request.cost());
        products.saveAndFlush(product);
        audit.record(tenantId, userId, "INVENTORY_ENTRY", "PRODUCT", product.getId(),
                java.util.Map.of("quantity", previous), java.util.Map.of("quantity", next));
        return InventoryDto.Movement.from(movements.save(movement), product.getName());
    }

    @Transactional
    public InventoryDto.Movement adjustment(UUID tenantId, UUID userId, InventoryDto.Adjustment request) {
        Product product = requireTracked(tenantId, request.productId());
        BigDecimal previous = product.getStockQuantity();
        BigDecimal next = request.newQuantity();
        if (next.compareTo(previous) == 0) throw new BusinessException(HttpStatus.BAD_REQUEST, "STOCK_UNCHANGED", "A nova quantidade é igual ao estoque atual.");
        product.setStockQuantity(next);
        InventoryMovement movement = InventoryMovement.change(tenantId, product.getId(), "ADJUSTMENT", next.subtract(previous).abs(),
                previous, next, request.reason().trim(), null, null, userId, null);
        products.saveAndFlush(product);
        audit.record(tenantId, userId, "INVENTORY_ADJUSTED", "PRODUCT", product.getId(),
                java.util.Map.of("quantity", previous), java.util.Map.of("quantity", next, "reason", request.reason().trim()));
        return InventoryDto.Movement.from(movements.save(movement), product.getName());
    }

    public Product requireTracked(UUID tenantId, UUID productId) {
        Product product = products.findForUpdate(productId, tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Produto não encontrado."));
        if (!product.isTrackStock()) throw new BusinessException(HttpStatus.BAD_REQUEST, "STOCK_NOT_TRACKED", "O produto não controla estoque.");
        return product;
    }

    public void sale(UUID tenantId, UUID userId, UUID saleId, Product product, BigDecimal quantity) {
        if (!product.isTrackStock()) return;
        BigDecimal previous = product.getStockQuantity();
        BigDecimal next = previous.subtract(quantity);
        if (next.signum() < 0) throw new BusinessException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                "Estoque insuficiente para " + product.getName() + ".",
                java.util.Map.of("available", previous, "requested", quantity));
        product.setStockQuantity(next);
        products.saveAndFlush(product);
        movements.save(InventoryMovement.change(tenantId, product.getId(), "SALE", quantity,
                previous, next, "Fechamento de comanda", "SALE", saleId, userId, null));
    }
    public void restoreSale(UUID tenantId, UUID userId, UUID saleId, Product product, BigDecimal quantity) {
        BigDecimal previous = product.getStockQuantity();
        BigDecimal next = previous.add(quantity);
        product.setStockQuantity(next);
        products.saveAndFlush(product);
        movements.save(InventoryMovement.change(tenantId, product.getId(), "SALE_CANCELLATION", quantity,
                previous, next, "Cancelamento de venda", "SALE", saleId, userId, null));
    }

    private void checkPage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION", "Paginação inválida.");
    }
}
