package com.goup.comandas.customer.entity;

import com.goup.comandas.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "customers")
public class Customer extends BaseEntity {
    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;
    @Column(nullable = false, length = 160)
    private String name;
    @Column(length = 30)
    private String phone;
    @Column(length = 20)
    private String cpf;
    @Column(length = 1000)
    private String notes;
    @Column(nullable = false)
    private boolean active = true;

    protected Customer() {}
    public Customer(UUID tenantId) { this.tenantId = tenantId; }

    public void update(String name, String phone, String cpf, String notes) {
        this.name = name.trim();
        this.phone = clean(phone);
        this.cpf = clean(cpf);
        this.notes = clean(notes);
    }
    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    public void setActive(boolean active) { this.active = active; }
    public UUID getTenantId() { return tenantId; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getCpf() { return cpf; }
    public String getNotes() { return notes; }
    public boolean isActive() { return active; }
}
