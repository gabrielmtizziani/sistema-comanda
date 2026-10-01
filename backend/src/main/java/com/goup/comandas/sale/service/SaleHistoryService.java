package com.goup.comandas.sale.service;

import com.goup.comandas.cash.entity.CashRegister;
import com.goup.comandas.cash.service.CashRegisterService;
import com.goup.comandas.inventory.entity.InventoryMovement;
import com.goup.comandas.inventory.repository.InventoryMovementRepository;
import com.goup.comandas.inventory.service.InventoryService;
import com.goup.comandas.product.entity.Product;
import com.goup.comandas.product.repository.ProductRepository;
import com.goup.comandas.sale.dto.SaleDto;
import com.goup.comandas.sale.entity.Payment;
import com.goup.comandas.sale.entity.PaymentMethod;
import com.goup.comandas.sale.entity.Sale;
import com.goup.comandas.sale.repository.PaymentRepository;
import com.goup.comandas.sale.repository.SaleItemRepository;
import com.goup.comandas.sale.repository.SaleRepository;
import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.shared.service.AuditService;
import com.goup.comandas.shared.service.DateWindow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SaleHistoryService {
    private final SaleRepository sales;
    private final SaleItemRepository items;
    private final PaymentRepository payments;
    private final InventoryMovementRepository movements;
    private final ProductRepository products;
    private final InventoryService inventory;
    private final CashRegisterService cash;
    private final AuditService audit;

    public SaleHistoryService(SaleRepository sales, SaleItemRepository items, PaymentRepository payments,
                              InventoryMovementRepository movements, ProductRepository products,
                              InventoryService inventory, CashRegisterService cash, AuditService audit) {
        this.sales=sales; this.items=items; this.payments=payments; this.movements=movements;
        this.products=products; this.inventory=inventory; this.cash=cash; this.audit=audit;
    }

    @Transactional(readOnly=true)
    public SaleDto.PageResponse<SaleDto.Summary> list(UUID tenantId, LocalDate from, LocalDate to,
                                                        String status, String search, PaymentMethod method,
                                                        int page, int size) {
        if (page<0 || size<1 || size>100) throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PAGINATION", "Paginação inválida.");
        if (status != null && !status.equals("COMPLETED") && !status.equals("CANCELLED"))
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_SALE_STATUS", "Status de venda inválido.");
        DateWindow window=DateWindow.of(from,to,30);
        String query=search==null ? "" : search.trim();
        if (query.length()>120) throw new BusinessException(HttpStatus.BAD_REQUEST,"INVALID_SEARCH","Busca muito longa.");
        long number=-1;
        if (query.matches("#?\\d{1,18}")) number=Long.parseLong(query.replace("#", ""));
        Page<Sale> result=sales.search(tenantId,window.start(),window.endExclusive(),status,query,number,method,
                PageRequest.of(page,size, Sort.by(Sort.Direction.DESC,"createdAt")));
        List<UUID> saleIds=result.stream().map(Sale::getId).toList();
        Map<UUID,List<Payment>> bySale=saleIds.isEmpty() ? Map.of() : payments.findByTenantIdAndSaleIdIn(tenantId,saleIds)
                .stream().collect(Collectors.groupingBy(Payment::getSaleId));
        return new SaleDto.PageResponse<>(result.stream().map(sale -> SaleDto.Summary.from(sale,
                bySale.getOrDefault(sale.getId(),List.of()))).toList(),page,size,result.getTotalElements(),result.getTotalPages());
    }

    @Transactional(readOnly=true)
    public SaleDto.Detail detail(UUID tenantId, UUID saleId, UUID userId, boolean admin) {
        Sale sale=requireSale(tenantId,saleId);
        if (!admin && !sale.getCreatedBy().equals(userId)) throw notFound();
        return response(tenantId,sale);
    }

    @Transactional(readOnly=true)
    public SaleDto.Detail detailByTab(UUID tenantId, UUID tabId, UUID userId, boolean admin) {
        Sale sale=sales.findByTabIdAndTenantId(tabId,tenantId).orElseThrow(this::notFound);
        if (!admin && !sale.getCreatedBy().equals(userId)) throw notFound();
        return response(tenantId,sale);
    }

    @Transactional
    public SaleDto.Detail cancel(UUID tenantId, UUID saleId, UUID userId, SaleDto.Cancel request) {
        Sale sale=sales.findForUpdate(saleId,tenantId).orElseThrow(this::notFound);
        if (!"COMPLETED".equals(sale.getStatus()))
            throw new BusinessException(HttpStatus.CONFLICT,"SALE_ALREADY_CANCELLED","A venda já foi cancelada.");
        String reason=request.reason().trim();
        CashRegister register=cash.requireOpen(tenantId);
        List<Payment> salePayments=payments.findByTenantIdAndSaleIdOrderByCreatedAtAsc(tenantId,saleId);
        List<InventoryMovement> originalMovements=movements.findByTenantIdAndReferenceTypeAndReferenceIdAndType(
                tenantId,"SALE",saleId,"SALE");
        Map<UUID,BigDecimal> restock=originalMovements.stream().collect(Collectors.toMap(
                InventoryMovement::getProductId, InventoryMovement::getQuantity, BigDecimal::add));
        Map<UUID,Product> locked=new HashMap<>();
        for (UUID productId : restock.keySet().stream().sorted().toList()) {
            Product product=products.findForUpdate(productId,tenantId).orElseThrow(() ->
                    new BusinessException(HttpStatus.CONFLICT,"PRODUCT_NOT_FOUND","Produto da venda não encontrado."));
            locked.put(productId,product);
        }
        for (Payment payment : salePayments) {
            BigDecimal net=payment.getMethod()==PaymentMethod.CASH
                    ? payment.getReceivedAmount().subtract(payment.getChangeAmount()) : payment.getAmount();
            cash.recordRefund(tenantId,userId,register,saleId,payment.getMethod().name(),net,reason);
        }
        for (UUID productId : restock.keySet().stream().sorted().toList())
            inventory.restoreSale(tenantId,userId,saleId,locked.get(productId),restock.get(productId));
        sale.cancel(userId,reason);
        sales.saveAndFlush(sale);
        audit.record(tenantId,userId,"SALE_CANCELLED","SALE",saleId,
                Map.of("status","COMPLETED","total",sale.getTotal()),
                Map.of("status","CANCELLED","reason",reason));
        return response(tenantId,sale);
    }

    private SaleDto.Detail response(UUID tenantId, Sale sale) {
        return SaleDto.Detail.from(sale,items.findByTenantIdAndSaleId(tenantId,sale.getId()),
                payments.findByTenantIdAndSaleIdOrderByCreatedAtAsc(tenantId,sale.getId()));
    }
    private Sale requireSale(UUID tenantId, UUID id) { return sales.findByIdAndTenantId(id,tenantId).orElseThrow(this::notFound); }
    private BusinessException notFound() { return new BusinessException(HttpStatus.NOT_FOUND,"SALE_NOT_FOUND","Venda não encontrada."); }
}
