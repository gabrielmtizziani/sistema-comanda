package com.goup.comandas.cash.repository;

import com.goup.comandas.cash.entity.CashRegister;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CashRegisterRepository extends JpaRepository<CashRegister, UUID> {
    Optional<CashRegister> findByTenantIdAndStatus(UUID tenantId, String status);
    Optional<CashRegister> findByIdAndTenantIdAndStatus(UUID id, UUID tenantId, String status);
    List<CashRegister> findByTenantIdOrderByOpenedAtDesc(UUID tenantId);
    Page<CashRegister> findByTenantIdAndStatus(UUID tenantId, String status, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from CashRegister c where c.tenantId=:tenantId and c.status='OPEN'")
    Optional<CashRegister> findOpenForUpdate(@Param("tenantId") UUID tenantId);
}
