package com.goup.comandas.table.repository;

import com.goup.comandas.table.entity.RestaurantTable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, UUID> {
    List<RestaurantTable> findAllByTenantIdOrderByNumberAsc(UUID tenantId);
    Optional<RestaurantTable> findByIdAndTenantId(UUID id, UUID tenantId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from RestaurantTable t where t.id = :id and t.tenantId = :tenantId")
    Optional<RestaurantTable> findForUpdate(@Param("id") UUID id, @Param("tenantId") UUID tenantId);
    boolean existsByTenantIdAndNumber(UUID tenantId, int number);
    boolean existsByTenantIdAndNumberAndIdNot(UUID tenantId, int number, UUID id);
}
