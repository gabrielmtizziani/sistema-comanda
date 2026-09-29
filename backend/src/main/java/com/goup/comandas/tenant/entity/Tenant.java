package com.goup.comandas.tenant.entity;

import com.goup.comandas.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "tenants")
public class Tenant extends BaseEntity {

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @Column(nullable = false)
    private boolean active;

    protected Tenant() {
    }

    private Tenant(String name, String slug) {
        this.name = name;
        this.slug = slug;
        this.active = true;
    }

    public static Tenant create(String name, String slug) {
        return new Tenant(name.trim(), slug.trim().toLowerCase());
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
