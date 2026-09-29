package com.goup.comandas.inventory.repository;

import com.goup.comandas.inventory.entity.InventoryMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.UUID;
import java.util.List;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, UUID> {
    Page<InventoryMovement> findByTenantIdOrderByCreatedAtDesc(UUID tenantId, Pageable pageable);
    Page<InventoryMovement> findByTenantIdAndProductIdOrderByCreatedAtDesc(UUID tenantId, UUID productId, Pageable pageable);
    List<InventoryMovement> findByTenantIdAndReferenceTypeAndReferenceIdAndType(UUID tenantId, String referenceType,
                                                                                 UUID referenceId, String type);
}
