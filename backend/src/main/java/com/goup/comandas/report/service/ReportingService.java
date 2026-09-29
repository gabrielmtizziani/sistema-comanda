package com.goup.comandas.report.service;

import com.goup.comandas.report.dto.ReportDto;
import com.goup.comandas.shared.service.DateWindow;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class ReportingService {
    private final JdbcTemplate jdbc;
    public ReportingService(JdbcTemplate jdbc) { this.jdbc=jdbc; }

    @Transactional(readOnly=true)
    public ReportDto.Dashboard dashboard(UUID tenantId, boolean admin) {
        Long openTabs=jdbc.queryForObject("SELECT count(*) FROM tabs WHERE tenant_id=? AND status IN ('OPEN','WAITING_PAYMENT')",
                Long.class,tenantId);
        List<ReportDto.RecentTab> recent=jdbc.query("""
            SELECT t.id,t.number,rt.number AS table_number,c.name AS customer_name,t.status,t.total,t.opened_at
            FROM tabs t LEFT JOIN restaurant_tables rt ON rt.id=t.restaurant_table_id
            LEFT JOIN customers c ON c.id=t.customer_id
            WHERE t.tenant_id=? AND t.status IN ('OPEN','WAITING_PAYMENT')
            ORDER BY t.opened_at DESC LIMIT 5
            """,(rs,row)->new ReportDto.RecentTab(rs.getObject("id",UUID.class),rs.getLong("number"),
                (Integer)rs.getObject("table_number"),rs.getString("customer_name"),rs.getString("status"),
                rs.getBigDecimal("total"),rs.getTimestamp("opened_at").toInstant()),tenantId);
        List<ReportDto.LowStock> lowStock=jdbc.query("""
            SELECT id,name,stock_quantity,minimum_stock FROM products
            WHERE tenant_id=? AND active=true AND track_stock=true AND stock_quantity<=minimum_stock
            ORDER BY stock_quantity ASC,name ASC LIMIT 5
            """,(rs,row)->new ReportDto.LowStock(rs.getObject("id",UUID.class),rs.getString("name"),
                rs.getBigDecimal("stock_quantity"),rs.getBigDecimal("minimum_stock")),tenantId);
        if (!admin) return new ReportDto.Dashboard(openTabs==null?0:openTabs,null,null,null,lowStock,recent,Map.of());
        DateWindow today=DateWindow.of(null,null,1);
        Totals totals=totals(tenantId,today);
        Map<String,BigDecimal> methods=new LinkedHashMap<>();
        for (ReportDto.PaymentMethodTotal item : paymentMethodRows(tenantId,today)) methods.put(item.method(),item.amount());
        return new ReportDto.Dashboard(openTabs==null?0:openTabs,totals.revenue(),totals.orders(),
                average(totals),lowStock,recent,methods);
    }

    @Transactional(readOnly=true)
    public ReportDto.SalesSummary salesSummary(UUID tenantId, LocalDate from, LocalDate to) {
        DateWindow window=DateWindow.of(from,to,7);
        Totals totals=totals(tenantId,window);
        Map<LocalDate,ReportDto.DailySale> byDay=new HashMap<>();
        jdbc.query("""
            SELECT (created_at AT TIME ZONE 'America/Sao_Paulo')::date AS day,
                   count(*) AS orders,COALESCE(sum(total),0) AS revenue
            FROM sales WHERE tenant_id=? AND status='COMPLETED' AND created_at>=? AND created_at<?
            GROUP BY day ORDER BY day
            """,rs->{
                LocalDate date=rs.getDate("day").toLocalDate();
                byDay.put(date,new ReportDto.DailySale(date,rs.getLong("orders"),rs.getBigDecimal("revenue")));
            },tenantId,start(window),end(window));
        List<ReportDto.DailySale> daily=window.from().datesUntil(window.to().plusDays(1))
                .map(date->byDay.getOrDefault(date,new ReportDto.DailySale(date,0,BigDecimal.ZERO.setScale(2))))
                .toList();
        return new ReportDto.SalesSummary(window.from(),window.to(),totals.orders(),totals.revenue(),average(totals),daily);
    }

    @Transactional(readOnly=true)
    public ReportDto.TopProducts topProducts(UUID tenantId, LocalDate from, LocalDate to) {
        DateWindow window=DateWindow.of(from,to,7);
        List<ReportDto.TopProduct> rows=jdbc.query("""
            SELECT si.product_id,(array_agg(si.product_name_snapshot ORDER BY s.created_at DESC))[1] AS name,
                   sum(si.quantity) AS quantity,sum(si.subtotal) AS revenue
            FROM sale_items si JOIN sales s ON s.id=si.sale_id AND s.tenant_id=si.tenant_id
            WHERE s.tenant_id=? AND s.status='COMPLETED' AND s.created_at>=? AND s.created_at<?
            GROUP BY si.product_id ORDER BY quantity DESC,revenue DESC LIMIT 20
            """,(rs,row)->new ReportDto.TopProduct(rs.getObject("product_id",UUID.class),rs.getString("name"),
                rs.getBigDecimal("quantity"),rs.getBigDecimal("revenue")),tenantId,start(window),end(window));
        return new ReportDto.TopProducts(window.from(),window.to(),rows);
    }

    @Transactional(readOnly=true)
    public ReportDto.PaymentMethods paymentMethods(UUID tenantId, LocalDate from, LocalDate to) {
        DateWindow window=DateWindow.of(from,to,7);
        List<ReportDto.PaymentMethodTotal> rows=paymentMethodRows(tenantId,window);
        BigDecimal total=rows.stream().map(ReportDto.PaymentMethodTotal::amount).reduce(BigDecimal.ZERO,BigDecimal::add);
        List<ReportDto.PaymentMethodTotal> withPercent=rows.stream().map(row->new ReportDto.PaymentMethodTotal(
                row.method(),row.amount(),total.signum()==0?BigDecimal.ZERO:row.amount()
                .multiply(new BigDecimal("100")).divide(total,1,RoundingMode.HALF_UP))).toList();
        return new ReportDto.PaymentMethods(window.from(),window.to(),total,withPercent);
    }

    private List<ReportDto.PaymentMethodTotal> paymentMethodRows(UUID tenantId, DateWindow window) {
        return jdbc.query("""
            SELECT p.method,COALESCE(sum(CASE WHEN p.method='CASH'
                 THEN p.received_amount-p.change_amount ELSE p.amount END),0) AS amount
            FROM payments p JOIN sales s ON s.id=p.sale_id AND s.tenant_id=p.tenant_id
            WHERE s.tenant_id=? AND s.status='COMPLETED' AND s.created_at>=? AND s.created_at<?
            GROUP BY p.method ORDER BY amount DESC
            """,(rs,row)->new ReportDto.PaymentMethodTotal(rs.getString("method"),rs.getBigDecimal("amount"),
                BigDecimal.ZERO),tenantId,start(window),end(window));
    }
    private Totals totals(UUID tenantId, DateWindow window) {
        return jdbc.queryForObject("""
            SELECT count(*) AS orders,COALESCE(sum(total),0) AS revenue FROM sales
            WHERE tenant_id=? AND status='COMPLETED' AND created_at>=? AND created_at<?
            """,(rs,row)->new Totals(rs.getLong("orders"),rs.getBigDecimal("revenue")),
                tenantId,start(window),end(window));
    }
    private BigDecimal average(Totals totals) {
        return totals.orders()==0?BigDecimal.ZERO.setScale(2):totals.revenue()
                .divide(BigDecimal.valueOf(totals.orders()),2,RoundingMode.HALF_UP);
    }
    private OffsetDateTime start(DateWindow window) { return OffsetDateTime.ofInstant(window.start(),ZoneOffset.UTC); }
    private OffsetDateTime end(DateWindow window) { return OffsetDateTime.ofInstant(window.endExclusive(),ZoneOffset.UTC); }
    private record Totals(long orders,BigDecimal revenue) {}
}
