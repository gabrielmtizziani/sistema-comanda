package com.goup.comandas.product.repository;

import com.goup.comandas.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    @EntityGraph(attributePaths = "category")
    Optional<Product> findByIdAndTenantId(UUID id, UUID tenantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "category")
    @Query("select p from Product p where p.id = :id and p.tenantId = :tenantId")
    Optional<Product> findForUpdate(@Param("id") UUID id, @Param("tenantId") UUID tenantId);

    @EntityGraph(attributePaths = "category")
    @Query("select p from Product p where p.tenantId=:tenantId and p.trackStock=true and " +
            "(:lowStock=false or p.stockQuantity<=p.minimumStock)")
    Page<Product> inventory(@Param("tenantId") UUID tenantId, @Param("lowStock") boolean lowStock, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    @Query("""
            SELECT p FROM Product p WHERE p.tenantId = :tenantId
            AND (:search = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
                 OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :search, '%')))
            AND (:categoryId IS NULL OR p.category.id = :categoryId)
            AND (:active IS NULL OR p.active = :active)
            AND (:lowStock = false OR (p.trackStock = true AND p.stockQuantity <= p.minimumStock))
            """)
    Page<Product> search(@Param("tenantId") UUID tenantId, @Param("search") String search,
                         @Param("categoryId") UUID categoryId, @Param("active") Boolean active,
                         @Param("lowStock") boolean lowStock, Pageable pageable);

    boolean existsByTenantIdAndSkuIgnoreCase(UUID tenantId, String sku);
    boolean existsByTenantIdAndSkuIgnoreCaseAndIdNot(UUID tenantId, String sku, UUID id);
    boolean existsByTenantIdAndNameIgnoreCase(UUID tenantId, String name);
    boolean existsByTenantIdAndNameIgnoreCaseAndIdNot(UUID tenantId, String name, UUID id);
}
