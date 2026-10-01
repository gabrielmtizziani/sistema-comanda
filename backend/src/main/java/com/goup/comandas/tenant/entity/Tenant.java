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

    @Column(name = "trade_name", length = 120)
    private String tradeName;

    @Column(name = "tax_id", length = 18)
    private String taxId;

    @Column(length = 25)
    private String phone;

    @Column(length = 25)
    private String whatsapp;

    @Column(length = 500)
    private String address;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(name = "print_width_mm", nullable = false)
    private int printWidthMm;

    @Column(name = "require_open_cash")
    private Boolean requireOpenCash;

    protected Tenant() {
    }

    private Tenant(String name, String slug) {
        this.name = name;
        this.slug = slug;
        this.active = true;
        this.printWidthMm = 80;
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

    public String getTradeName() { return tradeName; }
    public String getTaxId() { return taxId; }
    public String getPhone() { return phone; }
    public String getWhatsapp() { return whatsapp; }
    public String getAddress() { return address; }
    public String getLogoUrl() { return logoUrl; }
    public int getPrintWidthMm() { return printWidthMm; }
    public boolean isRequireOpenCash(boolean defaultValue) { return requireOpenCash == null ? defaultValue : requireOpenCash; }

    public void updateSettings(String name, String tradeName, String taxId, String phone, String whatsapp,
                               String address, String logoUrl, int printWidthMm, boolean requireOpenCash) {
        this.name = name.trim();
        this.tradeName = blankToNull(tradeName);
        this.taxId = blankToNull(taxId);
        this.phone = blankToNull(phone);
        this.whatsapp = blankToNull(whatsapp);
        this.address = blankToNull(address);
        this.logoUrl = blankToNull(logoUrl);
        this.printWidthMm = printWidthMm;
        this.requireOpenCash = requireOpenCash;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
