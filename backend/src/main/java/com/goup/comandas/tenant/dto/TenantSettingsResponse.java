package com.goup.comandas.tenant.dto;

import com.goup.comandas.tenant.entity.Tenant;

public record TenantSettingsResponse(
        String name, String tradeName, String taxId, String phone, String whatsapp,
        String address, String logoUrl, int printWidthMm, boolean requireOpenCash
) {
    public static TenantSettingsResponse from(Tenant tenant, boolean defaultRequireOpenCash) {
        return new TenantSettingsResponse(tenant.getName(), tenant.getTradeName(), tenant.getTaxId(),
                tenant.getPhone(), tenant.getWhatsapp(), tenant.getAddress(), tenant.getLogoUrl(),
                tenant.getPrintWidthMm(), tenant.isRequireOpenCash(defaultRequireOpenCash));
    }
}
