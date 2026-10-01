package com.goup.comandas.tab.service;

import com.goup.comandas.customer.entity.Customer;
import com.goup.comandas.customer.service.CustomerService;
import com.goup.comandas.product.entity.Product;
import com.goup.comandas.product.repository.ProductRepository;
import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.tab.dto.TabDto;
import com.goup.comandas.tab.entity.*;
import com.goup.comandas.tab.repository.TabItemRepository;
import com.goup.comandas.tab.repository.TabRepository;
import com.goup.comandas.table.entity.RestaurantTable;
import com.goup.comandas.table.entity.TableStatus;
import com.goup.comandas.table.service.RestaurantTableService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class TabService {
    private final TabRepository tabs;
    private final TabItemRepository items;
    private final ProductRepository products;
    private final CustomerService customers;
    private final RestaurantTableService tables;
    private final JdbcTemplate jdbc;

    public TabService(TabRepository tabs, TabItemRepository items, ProductRepository products,
                      CustomerService customers, RestaurantTableService tables, JdbcTemplate jdbc) {
        this.tabs = tabs; this.items = items; this.products = products;
        this.customers = customers; this.tables = tables; this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public TabDto.PageResponse list(UUID tenantId, TabStatus status, UUID tableId, String search, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION", "Paginação inválida.");
        String term = search == null ? "" : search.trim();
        if (term.length() > 120) throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_SEARCH", "Busca muito longa.");
        long number = parseNumber(term);
        int tableNumber = number > Integer.MAX_VALUE ? -1 : (int) number;
        return TabDto.PageResponse.from(tabs.search(tenantId, status != null, status == null ? TabStatus.OPEN : status,
                tableId != null, tableId == null ? new UUID(0, 0) : tableId,
                term, number, tableNumber, PageRequest.of(page, size, Sort.by("openedAt").descending())));
    }

    @Transactional(readOnly = true)
    public TabDto.Response get(UUID tenantId, UUID id) {
        Tab tab = tabs.findByIdAndTenantId(id, tenantId).orElseThrow(() -> notFound());
        return response(tab);
    }

    @Transactional
    public TabDto.Response open(UUID tenantId, UUID userId, TabDto.Create request) {
        Customer customer = request.customerId() == null ? null : customers.require(tenantId, request.customerId());
        if (customer != null && !customer.isActive()) throw new BusinessException(HttpStatus.BAD_REQUEST, "CUSTOMER_INACTIVE", "Selecione um cliente ativo.");
        RestaurantTable table = request.tableId() == null ? null : availableTable(tenantId, request.tableId());
        jdbc.update("INSERT INTO tenant_sequences (tenant_id, sequence_name, current_value) VALUES (?, 'TAB', 0) ON CONFLICT DO NOTHING", tenantId);
        Long next = jdbc.queryForObject("UPDATE tenant_sequences SET current_value = current_value + 1 WHERE tenant_id = ? AND sequence_name = 'TAB' RETURNING current_value", Long.class, tenantId);
        Tab tab = tabs.saveAndFlush(new Tab(tenantId, next, customer, table, request.notes(), userId));
        if (table != null) table.setStatus(TableStatus.OCCUPIED);
        return response(tab);
    }

    @Transactional
    public TabDto.Response addItem(UUID tenantId, UUID tabId, UUID userId, TabDto.AddItem request) {
        Tab tab = requireForUpdate(tenantId, tabId);
        tab.requireEditable();
        Product product = products.findByIdAndTenantId(request.productId(), tenantId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND", "Produto não encontrado."));
        if (!product.isActive()) throw new BusinessException(HttpStatus.BAD_REQUEST, "PRODUCT_INACTIVE", "Produto inativo não pode ser adicionado.");
        items.saveAndFlush(new TabItem(tenantId, tab, product.getId(), product.getName(), product.getSalePrice(),
                request.quantity(), request.notes(), userId));
        recalculate(tab);
        return response(tab);
    }

    @Transactional
    public TabDto.Response updateItem(UUID tenantId, UUID tabId, UUID itemId, TabDto.UpdateItem request) {
        Tab tab = requireForUpdate(tenantId, tabId);
        tab.requireEditable();
        TabItem item = requireItem(tenantId, tabId, itemId);
        requireActive(item);
        item.update(request.quantity(), request.notes());
        items.saveAndFlush(item);
        recalculate(tab);
        return response(tab);
    }

    @Transactional
    public TabDto.Response cancelItem(UUID tenantId, UUID tabId, UUID itemId, UUID userId, TabDto.Cancel request) {
        Tab tab = requireForUpdate(tenantId, tabId);
        tab.requireEditable();
        TabItem item = requireItem(tenantId, tabId, itemId);
        requireActive(item);
        item.cancel(userId, request.reason());
        items.saveAndFlush(item);
        recalculate(tab);
        return response(tab);
    }

    @Transactional
    public TabDto.Response discount(UUID tenantId, UUID tabId, UUID userId, TabDto.Discount request) {
        Tab tab = requireForUpdate(tenantId, tabId);
        if ((request.type() == null) != (request.value() == null))
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_DISCOUNT", "Informe tipo e valor juntos, ou limpe ambos.");
        tab.applyDiscount(request.type(), request.value(), request.reason(), userId);
        recalculate(tab);
        return response(tab);
    }

    @Transactional
    public TabDto.Response transfer(UUID tenantId, UUID tabId, TabDto.Transfer request) {
        Tab tab = requireForUpdate(tenantId, tabId);
        tab.requireEditable();
        RestaurantTable previous = tab.getRestaurantTable();
        if (previous != null && previous.getId().equals(request.tableId())) return response(tab);
        RestaurantTable destination = request.tableId() == null ? null : availableTable(tenantId, request.tableId());
        if (previous != null) {
            RestaurantTable lockedPrevious = tables.requireForUpdate(tenantId, previous.getId());
            lockedPrevious.setStatus(TableStatus.FREE);
        }
        if (destination != null) destination.setStatus(TableStatus.OCCUPIED);
        tab.transfer(destination);
        tabs.saveAndFlush(tab);
        return response(tab);
    }

    @Transactional
    public TabDto.Response waitPayment(UUID tenantId, UUID tabId) {
        Tab tab = requireForUpdate(tenantId, tabId);
        if (items.findAllByTenantIdAndTab_IdOrderByCreatedAtAsc(tenantId, tabId).stream().noneMatch(i -> i.getStatus() == TabItemStatus.ACTIVE))
            throw new BusinessException(HttpStatus.CONFLICT, "TAB_EMPTY", "Adicione itens antes de aguardar pagamento.");
        tab.waitPayment();
        tabs.saveAndFlush(tab);
        return response(tab);
    }

    @Transactional
    public TabDto.Response reopen(UUID tenantId, UUID tabId) {
        Tab tab = requireForUpdate(tenantId, tabId);
        tab.reopen();
        tabs.saveAndFlush(tab);
        return response(tab);
    }

    @Transactional
    public TabDto.Response cancelTab(UUID tenantId, UUID tabId, UUID userId, TabDto.Cancel request) {
        Tab tab = requireForUpdate(tenantId, tabId);
        tab.cancel(userId, request.reason());
        if (tab.getRestaurantTable() != null) {
            tables.requireForUpdate(tenantId, tab.getRestaurantTable().getId()).setStatus(TableStatus.FREE);
        }
        tabs.saveAndFlush(tab);
        return response(tab);
    }

    private RestaurantTable availableTable(UUID tenantId, UUID id) {
        RestaurantTable table = tables.requireForUpdate(tenantId, id);
        if (!table.isActive() || table.getStatus() != TableStatus.FREE)
            throw new BusinessException(HttpStatus.CONFLICT, "TABLE_OCCUPIED", "Mesa indisponível para nova comanda.");
        return table;
    }
    private void recalculate(Tab tab) {
        BigDecimal subtotal = items.findAllByTenantIdAndTab_IdOrderByCreatedAtAsc(tab.getTenantId(), tab.getId()).stream()
                .filter(item -> item.getStatus() == TabItemStatus.ACTIVE)
                .map(TabItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        tab.recalculate(subtotal);
        tabs.saveAndFlush(tab);
    }
    private TabDto.Response response(Tab tab) {
        return TabDto.Response.from(tab, items.findAllByTenantIdAndTab_IdOrderByCreatedAtAsc(tab.getTenantId(), tab.getId()));
    }
    private Tab requireForUpdate(UUID tenantId, UUID id) {
        return tabs.findForUpdate(id, tenantId).orElseThrow(() -> notFound());
    }
    private TabItem requireItem(UUID tenantId, UUID tabId, UUID itemId) {
        return items.findByIdAndTenantIdAndTab_Id(itemId, tenantId, tabId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "TAB_ITEM_NOT_FOUND", "Item não encontrado."));
    }
    private void requireActive(TabItem item) {
        if (item.getStatus() != TabItemStatus.ACTIVE)
            throw new BusinessException(HttpStatus.CONFLICT, "TAB_ITEM_CANCELLED", "Item já cancelado.");
    }
    private long parseNumber(String search) {
        try { return Long.parseLong(search.replaceFirst("^#", "")); }
        catch (NumberFormatException exception) { return -1; }
    }
    private BusinessException notFound() { return new BusinessException(HttpStatus.NOT_FOUND, "TAB_NOT_FOUND", "Comanda não encontrada."); }
}
