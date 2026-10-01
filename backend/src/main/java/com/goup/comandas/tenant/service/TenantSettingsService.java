package com.goup.comandas.tenant.service;

import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.shared.service.AuditService;
import com.goup.comandas.tenant.dto.TenantSettingsRequest;
import com.goup.comandas.tenant.dto.TenantSettingsResponse;
import com.goup.comandas.tenant.entity.Tenant;
import com.goup.comandas.tenant.repository.TenantRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class TenantSettingsService {
    private final TenantRepository tenants;
    private final AuditService audit;
    private final boolean defaultRequireOpenCash;

    public TenantSettingsService(TenantRepository tenants, AuditService audit,
                                 @Value("${app.cash.require-open:true}") boolean defaultRequireOpenCash) {
        this.tenants = tenants;
        this.audit = audit;
        this.defaultRequireOpenCash = defaultRequireOpenCash;
    }

    @Transactional(readOnly = true)
    public TenantSettingsResponse get(UUID tenantId) {
        return TenantSettingsResponse.from(require(tenantId), defaultRequireOpenCash);
    }

    @Transactional
    public TenantSettingsResponse update(UUID tenantId, UUID actorId, TenantSettingsRequest request) {
        if (request.printWidthMm() != 58 && request.printWidthMm() != 80) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PRINT_WIDTH", "Escolha bobina de 58 ou 80 mm.");
        }
        if (request.logoUrl() != null && !request.logoUrl().isBlank()
                && !request.logoUrl().matches("https?://[^\\s]+")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_LOGO_URL", "Informe uma URL http ou https para a logo.");
        }
        Tenant tenant = require(tenantId);
        Map<String, Object> before = snapshot(tenant);
        tenant.updateSettings(request.name(), request.tradeName(), request.taxId(), request.phone(),
                request.whatsapp(), request.address(), request.logoUrl(), request.printWidthMm(), request.requireOpenCash());
        audit.record(tenantId, actorId, "TENANT_SETTINGS_UPDATED", "TENANT", tenantId, before, snapshot(tenant));
        return TenantSettingsResponse.from(tenant, defaultRequireOpenCash);
    }

    private Map<String, Object> snapshot(Tenant tenant) {
        Map<String, Object> value = new HashMap<>();
        value.put("name", tenant.getName());
        value.put("tradeName", tenant.getTradeName());
        value.put("taxId", tenant.getTaxId());
        value.put("phone", tenant.getPhone());
        value.put("whatsapp", tenant.getWhatsapp());
        value.put("address", tenant.getAddress());
        value.put("logoUrl", tenant.getLogoUrl());
        value.put("printWidthMm", tenant.getPrintWidthMm());
        value.put("requireOpenCash", tenant.isRequireOpenCash(defaultRequireOpenCash));
        return value;
    }

    private Tenant require(UUID tenantId) {
        return tenants.findByIdAndActiveTrue(tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TENANT_NOT_FOUND", "Estabelecimento não encontrado."));
    }
}
