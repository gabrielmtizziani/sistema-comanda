package com.goup.comandas.cash.repository;

import com.goup.comandas.cash.entity.CashMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface CashMovementRepository extends JpaRepository<CashMovement, UUID> {
    List<CashMovement> findByTenantIdAndCashRegisterIdOrderByCreatedAtAsc(UUID tenantId, UUID cashRegisterId);
}
