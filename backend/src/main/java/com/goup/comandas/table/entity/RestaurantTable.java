package com.goup.comandas.table.entity;

import com.goup.comandas.shared.entity.BaseEntity;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "restaurant_tables")
public class RestaurantTable extends BaseEntity {
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;
    @Column(nullable = false)
    private int number;
    @Column(length = 80)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TableStatus status = TableStatus.FREE;
    @Column(nullable = false)
    private boolean active = true;

    protected RestaurantTable() {}
    public RestaurantTable(UUID tenantId, int number, String name) {
        this.tenantId = tenantId;
        update(number, name);
    }
    public void update(int number, String name) {
        this.number = number;
        this.name = name == null || name.isBlank() ? null : name.trim();
    }
    public void setStatus(TableStatus status) {
        this.status = status;
        this.active = status != TableStatus.INACTIVE;
    }
    public UUID getTenantId() { return tenantId; }
    public int getNumber() { return number; }
    public String getName() { return name; }
    public TableStatus getStatus() { return status; }
    public boolean isActive() { return active; }
}
