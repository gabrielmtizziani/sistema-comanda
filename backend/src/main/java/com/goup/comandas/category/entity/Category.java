package com.goup.comandas.category.entity;

import com.goup.comandas.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "categories")
public class Category extends BaseEntity {
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    private boolean active = true;

    protected Category() {}

    public Category(UUID tenantId, String name, int displayOrder) {
        this.tenantId = tenantId;
        update(name, displayOrder);
    }

    public void update(String name, int displayOrder) {
        this.name = name.trim();
        this.displayOrder = displayOrder;
    }

    public void setActive(boolean active) { this.active = active; }
    public UUID getTenantId() { return tenantId; }
    public String getName() { return name; }
    public int getDisplayOrder() { return displayOrder; }
    public boolean isActive() { return active; }
}
