package com.goup.comandas.sale.repository;
import com.goup.comandas.sale.entity.SaleItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.util.List;
public interface SaleItemRepository extends JpaRepository<SaleItem,UUID> {
    List<SaleItem> findByTenantIdAndSaleId(UUID tenantId, UUID saleId);
}
