package com.goup.comandas.tab.repository;

import com.goup.comandas.tab.entity.Tab;
import com.goup.comandas.tab.entity.TabStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.UUID;

public interface TabRepository extends JpaRepository<Tab, UUID> {
    @EntityGraph(attributePaths = {"customer", "restaurantTable"})
    Optional<Tab> findByIdAndTenantId(UUID id, UUID tenantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"customer", "restaurantTable"})
    @Query("select t from Tab t where t.id = :id and t.tenantId = :tenantId")
    Optional<Tab> findForUpdate(@Param("id") UUID id, @Param("tenantId") UUID tenantId);

    @EntityGraph(attributePaths = {"customer", "restaurantTable"})
    @Query("""
            select t from Tab t left join t.customer c left join t.restaurantTable rt where t.tenantId = :tenantId
            and (:filterStatus = false or t.status = :status)
            and (:filterTable = false or t.restaurantTable.id = :tableId)
            and (:search = '' or lower(c.name) like lower(concat('%', :search, '%'))
                 or t.number = :number or rt.number = :tableNumber)
            """)
    Page<Tab> search(@Param("tenantId") UUID tenantId, @Param("filterStatus") boolean filterStatus,
                     @Param("status") TabStatus status, @Param("filterTable") boolean filterTable,
                     @Param("tableId") UUID tableId, @Param("search") String search,
                     @Param("number") long number, @Param("tableNumber") int tableNumber, Pageable pageable);
}
