package com.goup.comandas.sale.repository;
import com.goup.comandas.sale.entity.Sale;
import com.goup.comandas.sale.entity.PaymentMethod;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
public interface SaleRepository extends JpaRepository<Sale,UUID> {
    Optional<Sale> findByIdAndTenantId(UUID id, UUID tenantId);
    Optional<Sale> findByTabIdAndTenantId(UUID tabId, UUID tenantId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sale s where s.id=:id and s.tenantId=:tenantId")
    Optional<Sale> findForUpdate(@Param("id") UUID id, @Param("tenantId") UUID tenantId);
    @Query("""
            select s from Sale s where s.tenantId=:tenantId and s.createdAt>=:from and s.createdAt<:to
            and (:status is null or s.status=:status)
            and (:search='' or lower(s.customerName) like lower(concat('%', :search, '%'))
                 or lower(s.createdByName) like lower(concat('%', :search, '%'))
                 or s.number=:number or s.tabNumber=:number)
            and (:method is null or exists (select p.id from Payment p where p.tenantId=:tenantId
                 and p.saleId=s.id and p.method=:method))
            """)
    Page<Sale> search(@Param("tenantId") UUID tenantId, @Param("from") Instant from, @Param("to") Instant to,
                      @Param("status") String status, @Param("search") String search,
                      @Param("number") long number, @Param("method") PaymentMethod method, Pageable pageable);
}
