package com.goup.comandas.sale.repository;
import com.goup.comandas.sale.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.util.List;
public interface PaymentRepository extends JpaRepository<Payment,UUID> {
    List<Payment> findByTenantIdAndSaleIdOrderByCreatedAtAsc(UUID tenantId, UUID saleId);
    List<Payment> findByTenantIdAndSaleIdIn(UUID tenantId, List<UUID> saleIds);
}
