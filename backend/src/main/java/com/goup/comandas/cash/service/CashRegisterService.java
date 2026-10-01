package com.goup.comandas.cash.service;

import com.goup.comandas.cash.dto.CashDto;
import com.goup.comandas.cash.entity.CashMovement;
import com.goup.comandas.cash.entity.CashRegister;
import com.goup.comandas.cash.repository.CashMovementRepository;
import com.goup.comandas.cash.repository.CashRegisterRepository;
import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.shared.service.AuditService;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class CashRegisterService {
    private final CashRegisterRepository registers;
    private final CashMovementRepository movements;
    private final JdbcTemplate jdbc;
    private final AuditService audit;
    public CashRegisterService(CashRegisterRepository registers, CashMovementRepository movements, JdbcTemplate jdbc,
                               AuditService audit) {
        this.registers=registers; this.movements=movements; this.jdbc=jdbc; this.audit=audit;
    }
    @Transactional(readOnly=true)
    public CashDto.Register current(UUID tenantId) {
        return registers.findByTenantIdAndStatus(tenantId, "OPEN").map(register -> response(tenantId, register)).orElse(null);
    }
    @Transactional(readOnly=true)
    public List<CashDto.Register> history(UUID tenantId) {
        return registers.findByTenantIdAndStatus(tenantId, "CLOSED",
                PageRequest.of(0, 20, Sort.by("openedAt").descending())).getContent().stream()
                .map(register -> response(tenantId, register)).toList();
    }
    @Transactional(readOnly=true)
    public Page<CashDto.Register> history(UUID tenantId, int page, int size) {
        return registers.findByTenantIdAndStatus(tenantId, "CLOSED",
                PageRequest.of(page, size, Sort.by("openedAt").descending()))
                .map(CashDto.Register::withoutDetails);
    }
    @Transactional(readOnly=true)
    public CashDto.Register historyDetail(UUID tenantId, UUID id) {
        CashRegister register = registers.findByIdAndTenantIdAndStatus(id, tenantId, "CLOSED")
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "CASH_REGISTER_NOT_FOUND", "Caixa fechado não encontrado."));
        return response(tenantId, register);
    }
    @Transactional
    public CashDto.Register open(UUID tenantId, UUID userId, CashDto.Open request) {
        jdbc.queryForObject("SELECT id FROM tenants WHERE id = ? FOR UPDATE", UUID.class, tenantId);
        if (registers.findByTenantIdAndStatus(tenantId, "OPEN").isPresent())
            throw new BusinessException(HttpStatus.CONFLICT, "CASH_REGISTER_ALREADY_OPEN", "Já existe um caixa aberto.");
        CashRegister register=registers.saveAndFlush(new CashRegister(tenantId, userId, request.openingAmount()));
        movements.save(new CashMovement(tenantId, register.getId(), "OPENING", request.openingAmount(), "CASH", null,
                "Abertura de caixa", userId));
        audit.record(tenantId, userId, "CASH_REGISTER_OPENED", "CASH_REGISTER", register.getId(), null,
                java.util.Map.of("openingAmount", request.openingAmount()));
        return response(tenantId, register);
    }
    @Transactional
    public CashDto.Register supply(UUID tenantId, UUID userId, CashDto.Move request) {
        CashRegister register=requireOpen(tenantId);
        register.supply(request.amount());
        movements.save(new CashMovement(tenantId, register.getId(), "SUPPLY", request.amount(), "CASH", null,
                request.reason().trim(), userId));
        registers.saveAndFlush(register);
        audit.record(tenantId, userId, "CASH_SUPPLY", "CASH_REGISTER", register.getId(), null,
                java.util.Map.of("amount", request.amount(), "reason", request.reason().trim()));
        return response(tenantId, register);
    }
    @Transactional
    public CashDto.Register withdrawal(UUID tenantId, UUID userId, CashDto.Move request) {
        CashRegister register=requireOpen(tenantId);
        if (request.amount().compareTo(register.getExpectedAmount()) > 0)
            throw new BusinessException(HttpStatus.CONFLICT, "INSUFFICIENT_CASH", "Saldo esperado insuficiente para sangria.");
        register.withdrawal(request.amount());
        movements.save(new CashMovement(tenantId, register.getId(), "WITHDRAWAL", request.amount(), "CASH", null,
                request.reason().trim(), userId));
        registers.saveAndFlush(register);
        audit.record(tenantId, userId, "CASH_WITHDRAWAL", "CASH_REGISTER", register.getId(), null,
                java.util.Map.of("amount", request.amount(), "reason", request.reason().trim()));
        return response(tenantId, register);
    }
    @Transactional
    public CashDto.Register close(UUID tenantId, UUID userId, CashDto.Close request) {
        CashRegister register=requireOpen(tenantId);
        register.close(userId, request.countedCash());
        registers.saveAndFlush(register);
        audit.record(tenantId, userId, "CASH_REGISTER_CLOSED", "CASH_REGISTER", register.getId(), null,
                java.util.Map.of("expectedAmount", register.getExpectedAmount(), "countedAmount", request.countedCash(),
                        "difference", register.getDifferenceAmount()));
        return response(tenantId, register);
    }
    public CashRegister requireOpen(UUID tenantId) {
        return registers.findOpenForUpdate(tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.CONFLICT, "CASH_REGISTER_NOT_OPEN", "Abra o caixa antes de fechar a comanda."));
    }
    public void recordSale(UUID tenantId, UUID userId, CashRegister register, UUID saleId, String method, BigDecimal amount) {
        movements.save(new CashMovement(tenantId, register.getId(), "SALE", amount, method, saleId, null, userId));
        if ("CASH".equals(method)) register.supply(amount);
        registers.saveAndFlush(register);
    }
    public void recordRefund(UUID tenantId, UUID userId, CashRegister register, UUID saleId,
                             String method, BigDecimal amount, String reason) {
        if ("CASH".equals(method)) {
            if (register.getExpectedAmount().compareTo(amount) < 0)
                throw new BusinessException(HttpStatus.CONFLICT, "INSUFFICIENT_CASH", "Dinheiro esperado insuficiente para estornar a venda. Faça um suprimento antes.");
            register.withdrawal(amount);
        }
        movements.save(new CashMovement(tenantId, register.getId(), "REFUND", amount, method, saleId, reason, userId));
        registers.saveAndFlush(register);
    }
    private CashDto.Register response(UUID tenantId, CashRegister register) {
        return CashDto.Register.from(register, movements.findByTenantIdAndCashRegisterIdOrderByCreatedAtAsc(tenantId, register.getId()));
    }
}
