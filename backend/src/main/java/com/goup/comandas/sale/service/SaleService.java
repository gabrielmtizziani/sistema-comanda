package com.goup.comandas.sale.service;

import com.goup.comandas.cash.entity.CashRegister;
import com.goup.comandas.cash.service.CashRegisterService;
import com.goup.comandas.inventory.service.InventoryService;
import com.goup.comandas.product.entity.Product;
import com.goup.comandas.product.repository.ProductRepository;
import com.goup.comandas.sale.dto.CloseTabDto;
import com.goup.comandas.sale.entity.*;
import com.goup.comandas.sale.repository.*;
import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.shared.service.AuditService;
import com.goup.comandas.tab.entity.Tab;
import com.goup.comandas.tab.entity.TabItem;
import com.goup.comandas.tab.entity.TabItemStatus;
import com.goup.comandas.tab.repository.TabItemRepository;
import com.goup.comandas.tab.repository.TabRepository;
import com.goup.comandas.table.entity.TableStatus;
import com.goup.comandas.table.service.RestaurantTableService;
import com.goup.comandas.tenant.repository.TenantRepository;
import com.goup.comandas.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SaleService {
    private final TabRepository tabs;
    private final TabItemRepository tabItems;
    private final ProductRepository products;
    private final SaleRepository sales;
    private final SaleItemRepository saleItems;
    private final PaymentRepository payments;
    private final InventoryService inventory;
    private final CashRegisterService cash;
    private final RestaurantTableService tables;
    private final AuditService audit;
    private final UserRepository users;
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final TenantRepository tenants;
    private final boolean requireOpenCash;

    public SaleService(TabRepository tabs, TabItemRepository tabItems, ProductRepository products,
                       SaleRepository sales, SaleItemRepository saleItems, PaymentRepository payments,
                       InventoryService inventory, CashRegisterService cash, RestaurantTableService tables,
                       AuditService audit, UserRepository users, JdbcTemplate jdbc, ObjectMapper mapper,
                       TenantRepository tenants,
                       @Value("${app.cash.require-open:true}") boolean requireOpenCash) {
        this.tabs=tabs; this.tabItems=tabItems; this.products=products; this.sales=sales;
        this.saleItems=saleItems; this.payments=payments; this.inventory=inventory;
        this.cash=cash; this.tables=tables; this.audit=audit; this.users=users; this.jdbc=jdbc;
        this.mapper=mapper; this.tenants=tenants; this.requireOpenCash=requireOpenCash;
    }

    @Transactional
    public CloseTabDto.Response close(UUID tenantId, UUID tabId, UUID userId, String key, CloseTabDto.Request request) {
        if (key == null || key.isBlank() || key.length() > 120)
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY", "Informe uma chave de idempotência válida.");
        String requestHash = hash(tabId + ":" + mapper.writeValueAsString(request));
        int inserted = jdbc.update("""
            INSERT INTO idempotency_keys (id, tenant_id, key, operation, request_hash, created_at, expires_at)
            VALUES (?, ?, ?, 'CLOSE_TAB', ?, ?, ?) ON CONFLICT (tenant_id, key) DO NOTHING
            """, UUID.randomUUID(), tenantId, key, requestHash, OffsetDateTime.now(ZoneOffset.UTC),
                OffsetDateTime.now(ZoneOffset.UTC).plusDays(1));
        if (inserted == 0) {
            Stored stored = jdbc.query("""
                SELECT operation, request_hash, response_body::text AS body
                FROM idempotency_keys WHERE tenant_id=? AND key=? FOR UPDATE
                """, (rs, row) -> new Stored(rs.getString("operation"), rs.getString("request_hash"), rs.getString("body")),
                    tenantId, key).getFirst();
            if (!"CLOSE_TAB".equals(stored.operation()) || !requestHash.equals(stored.hash()))
                throw new BusinessException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED", "Esta chave já foi usada em outra operação.");
            return mapper.readValue(stored.body(), CloseTabDto.Response.class);
        }

        Tab tab = tabs.findForUpdate(tabId, tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TAB_NOT_FOUND", "Comanda não encontrada."));
        if (tab.getStatus() != com.goup.comandas.tab.entity.TabStatus.OPEN &&
                tab.getStatus() != com.goup.comandas.tab.entity.TabStatus.WAITING_PAYMENT)
            throw new BusinessException(HttpStatus.CONFLICT, "TAB_ALREADY_MODIFIED", "Comanda já encerrada ou modificada.");
        List<TabItem> active = tabItems.findAllByTenantIdAndTab_IdOrderByCreatedAtAsc(tenantId, tabId).stream()
                .filter(item -> item.getStatus() == TabItemStatus.ACTIVE).toList();
        if (active.isEmpty()) throw new BusinessException(HttpStatus.CONFLICT, "TAB_EMPTY", "Adicione itens antes de fechar a comanda.");
        tab.recalculate(active.stream().map(TabItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add));
        List<ValidatedTender> tenders = validatePayments(tab.getTotal(), request.payments());
        boolean cashRequired = tenants.findById(tenantId).orElseThrow().isRequireOpenCash(requireOpenCash);
        CashRegister register = cashRequired ? cash.requireOpen(tenantId) : cash.current(tenantId) == null ? null : cash.requireOpen(tenantId);
        if (register == null && tenders.stream().anyMatch(tender -> tender.method() == PaymentMethod.CASH)) {
            throw new BusinessException(HttpStatus.CONFLICT, "CASH_REGISTER_NOT_OPEN",
                    "Abra o caixa antes de receber um pagamento em dinheiro.");
        }

        Map<UUID, BigDecimal> requiredStock = active.stream().collect(Collectors.toMap(TabItem::getProductId,
                TabItem::getQuantity, BigDecimal::add));
        List<UUID> productIds = requiredStock.keySet().stream().sorted().toList();
        Map<UUID, Product> lockedProducts = new HashMap<>();
        for (UUID productId : productIds) {
            Product product = products.findForUpdate(productId, tenantId)
                    .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Produto não encontrado."));
            if (product.isTrackStock() && product.getStockQuantity().compareTo(requiredStock.get(productId)) < 0)
                throw new BusinessException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK", "Estoque insuficiente para " + product.getName() + ".",
                        Map.of("available", product.getStockQuantity(), "requested", requiredStock.get(productId)));
            lockedProducts.put(productId, product);
        }

        jdbc.update("INSERT INTO tenant_sequences (tenant_id, sequence_name, current_value) VALUES (?, 'SALE', 0) ON CONFLICT DO NOTHING", tenantId);
        Long saleNumber = jdbc.queryForObject("UPDATE tenant_sequences SET current_value=current_value+1 WHERE tenant_id=? AND sequence_name='SALE' RETURNING current_value", Long.class, tenantId);
        String userName = users.findByIdAndTenant_Id(userId, tenantId).orElseThrow().getName();
        Sale.TabSnapshot snapshot = new Sale.TabSnapshot(tabId, tab.getNumber(),
                tab.getCustomer() == null ? null : tab.getCustomer().getName(),
                tab.getRestaurantTable() == null ? null : tab.getRestaurantTable().getNumber());
        Sale sale = sales.saveAndFlush(new Sale(tenantId, saleNumber, snapshot, tab.getSubtotal(), tab.getDiscountAmount(), tab.getTotal(), userId, userName));
        saleItems.saveAll(active.stream().map(item -> new SaleItem(tenantId, sale.getId(), item)).toList());
        List<Payment> savedPayments = new ArrayList<>();
        for (ValidatedTender tender : tenders) {
            Payment payment = payments.save(new Payment(tenantId, sale.getId(), tender.method(), tender.amount(),
                    tender.received(), tender.change(), userId));
            savedPayments.add(payment);
            if (register != null) cash.recordSale(tenantId, userId, register, sale.getId(), tender.method().name(), tender.netAmount());
        }
        for (UUID productId : productIds) inventory.sale(tenantId, userId, sale.getId(), lockedProducts.get(productId), requiredStock.get(productId));
        tab.close(userId);
        tabs.saveAndFlush(tab);
        if (tab.getRestaurantTable() != null)
            tables.requireForUpdate(tenantId, tab.getRestaurantTable().getId()).setStatus(TableStatus.FREE);
        audit.record(tenantId, userId, "SALE_COMPLETED", "SALE", sale.getId(), null,
                Map.of("tabId", tabId.toString(), "total", tab.getTotal()));
        CloseTabDto.Response result = new CloseTabDto.Response(sale.getId(), sale.getNumber(), tabId, tab.getNumber(),
                tab.getSubtotal(), tab.getDiscountAmount(), tab.getTotal(),
                savedPayments.stream().map(CloseTabDto.Paid::from).toList(), tab.getClosedAt());
        jdbc.update("UPDATE idempotency_keys SET response_status=200, response_body=?::jsonb WHERE tenant_id=? AND key=?",
                mapper.writeValueAsString(result), tenantId, key);
        return result;
    }

    private List<ValidatedTender> validatePayments(BigDecimal total, List<CloseTabDto.Tender> requested) {
        if (requested == null) throw invalidPayments();
        if (total.signum() > 0 && requested.isEmpty()) throw invalidPayments();
        BigDecimal remaining = total;
        List<ValidatedTender> result = new ArrayList<>();
        for (CloseTabDto.Tender tender : requested) {
            if (tender == null || tender.method() == null || tender.amount() == null || tender.amount().signum() <= 0)
                throw invalidPayments();
            if (remaining.signum() <= 0) throw invalidPayments();
            BigDecimal excess = tender.amount().subtract(remaining).max(BigDecimal.ZERO);
            if (excess.signum() > 0 && tender.method() != PaymentMethod.CASH) throw invalidPayments();
            BigDecimal received = tender.receivedAmount();
            BigDecimal change = BigDecimal.ZERO.setScale(2);
            if (tender.method() == PaymentMethod.CASH) {
                if (received == null) received = tender.amount();
                if (received.compareTo(tender.amount()) < 0) throw invalidPayments();
                change = received.subtract(tender.amount()).add(excess);
            } else if (received != null) throw invalidPayments();
            result.add(new ValidatedTender(tender.method(), tender.amount(), received, change, tender.amount().subtract(excess)));
            remaining = remaining.subtract(tender.amount());
        }
        if (remaining.signum() > 0) throw invalidPayments();
        return result;
    }
    private BusinessException invalidPayments() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_TOTAL", "Os pagamentos devem cobrir o total; somente dinheiro pode excedê-lo para gerar troco.");
    }
    private String hash(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException exception) { throw new IllegalStateException(exception); }
    }
    private record Stored(String operation, String hash, String body) {}
    private record ValidatedTender(PaymentMethod method, BigDecimal amount, BigDecimal received, BigDecimal change, BigDecimal netAmount) {}
}
