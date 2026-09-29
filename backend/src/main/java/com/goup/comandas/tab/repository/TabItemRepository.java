package com.goup.comandas.tab.repository;

import com.goup.comandas.tab.entity.TabItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TabItemRepository extends JpaRepository<TabItem, UUID> {
    List<TabItem> findAllByTenantIdAndTab_IdOrderByCreatedAtAsc(UUID tenantId, UUID tabId);
    Optional<TabItem> findByIdAndTenantIdAndTab_Id(UUID id, UUID tenantId, UUID tabId);
}
