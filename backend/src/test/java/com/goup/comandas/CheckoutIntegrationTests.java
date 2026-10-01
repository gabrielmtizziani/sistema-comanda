package com.goup.comandas;

import com.goup.comandas.auth.security.JwtTokenService;
import com.goup.comandas.category.entity.Category;
import com.goup.comandas.category.repository.CategoryRepository;
import com.goup.comandas.inventory.repository.InventoryMovementRepository;
import com.goup.comandas.product.entity.Product;
import com.goup.comandas.product.entity.ProductUnit;
import com.goup.comandas.product.repository.ProductRepository;
import com.goup.comandas.sale.repository.PaymentRepository;
import com.goup.comandas.sale.repository.SaleRepository;
import com.goup.comandas.tab.repository.TabRepository;
import com.goup.comandas.tenant.entity.Tenant;
import com.goup.comandas.tenant.repository.TenantRepository;
import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.entity.UserRole;
import com.goup.comandas.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers @AutoConfigureMockMvc
@SpringBootTest(properties="app.jwt.secret=test_secret_with_at_least_32_characters_123456")
class CheckoutIntegrationTests {
    @Container @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JwtTokenService tokens;
    @Autowired TenantRepository tenants;
    @Autowired UserRepository users;
    @Autowired CategoryRepository categories;
    @Autowired ProductRepository products;
    @Autowired SaleRepository sales;
    @Autowired PaymentRepository payments;
    @Autowired InventoryMovementRepository inventoryMovements;
    @Autowired TabRepository tabs;

    private String admin;
    private String attendant;
    private Product product;
    private String tabId;

    @BeforeEach void setUp() throws Exception {
        String slug="checkout-"+UUID.randomUUID().toString().substring(0,8);
        Tenant tenant=tenants.save(Tenant.create("Checkout",slug));
        User adminUser=users.save(User.create(tenant,"Admin","admin@"+slug+".local","hash",UserRole.ADMIN));
        User attendantUser=users.save(User.create(tenant,"Atendente","atendente@"+slug+".local","hash",UserRole.ATTENDANT));
        admin="Bearer "+tokens.createAccessToken(adminUser);
        attendant="Bearer "+tokens.createAccessToken(attendantUser);
        Category category=categories.save(new Category(tenant.getId(),"Bebidas",1));
        product=new Product(tenant.getId(),category);
        product.update(category,"Suco",null,null,new BigDecimal("10.00"),null,ProductUnit.UNIT,true,BigDecimal.ONE);
        product.setInitialStock(new BigDecimal("5.000"));
        products.saveAndFlush(product);
        String opened=mvc.perform(post("/api/v1/tabs").header("Authorization",attendant).contentType(MediaType.APPLICATION_JSON)
                .content("{}" )).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        tabId=mapper.readTree(opened).get("id").stringValue();
        mvc.perform(post("/api/v1/tabs/{id}/items",tabId).header("Authorization",attendant)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productId\":\""+product.getId()+"\",\"quantity\":2}"))
                .andExpect(status().isCreated());
    }

    @Test void closesOnceAndReplaysSameResultWithoutDoubleCharging() throws Exception {
        mvc.perform(post("/api/v1/cash-register/open").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"openingAmount\":100}"))
                .andExpect(status().isCreated());
        String body="{\"payments\":[{\"method\":\"PIX\",\"amount\":5},{\"method\":\"CASH\",\"amount\":15,\"receivedAmount\":20}]}";
        String key=UUID.randomUUID().toString();
        String first=mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",key).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(20.00))
                .andExpect(jsonPath("$.payments[1].changeAmount").value(5.00))
                .andReturn().getResponse().getContentAsString();
        String second=mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",key).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(second).isEqualTo(first);
        mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TAB_ALREADY_MODIFIED"));
        assertThat(sales.count()).isEqualTo(1);
        assertThat(payments.count()).isEqualTo(2);
        assertThat(products.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualByComparingTo("3.000");
        assertThat(inventoryMovements.count()).isEqualTo(1);
        mvc.perform(get("/api/v1/cash-register/current").header("Authorization",admin))
                .andExpect(jsonPath("$.expectedAmount").value(115.00))
                .andExpect(jsonPath("$.paymentSummary.sales").value(20.00))
                .andExpect(jsonPath("$.paymentSummary.refunds").value(0.00))
                .andExpect(jsonPath("$.paymentSummary.methods[0].net").value(15.00))
                .andExpect(jsonPath("$.paymentSummary.methods[1].net").value(5.00))
                .andExpect(jsonPath("$.movements.length()").value(3));
        String current=mvc.perform(get("/api/v1/cash-register/current").header("Authorization",admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String registerId=mapper.readTree(current).get("id").stringValue();
        mvc.perform(post("/api/v1/cash-register/close").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"countedCash\":114}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.differenceAmount").value(-1))
                .andExpect(jsonPath("$.paymentSummary.net").value(20));
        mvc.perform(get("/api/v1/cash-register/history/{id}",registerId).header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.paymentSummary.sales").value(20))
                .andExpect(jsonPath("$.paymentSummary.methods[0].net").value(15))
                .andExpect(jsonPath("$.paymentSummary.methods[1].net").value(5));
        String otherSlug="caixa-outro-"+UUID.randomUUID().toString().substring(0,8);
        Tenant other=tenants.save(Tenant.create("Outro",otherSlug));
        User otherAdmin=users.save(User.create(other,"Admin","admin@"+otherSlug+".local","hash",UserRole.ADMIN));
        mvc.perform(get("/api/v1/cash-register/history/{id}",registerId)
                .header("Authorization","Bearer "+tokens.createAccessToken(otherAdmin)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/tabs/{id}",tabId).header("Authorization",admin))
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test void settingsAreAdminOnlyAndCanAllowCheckoutWithoutOpenCash() throws Exception {
        mvc.perform(get("/api/v1/settings").header("Authorization", attendant))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Checkout"))
                .andExpect(jsonPath("$.printWidthMm").value(80))
                .andExpect(jsonPath("$.requireOpenCash").value(true));
        String body = "{\"name\":\"Checkout Novo\",\"tradeName\":\"Balcão Central\",\"printWidthMm\":58,\"requireOpenCash\":false}";
        mvc.perform(put("/api/v1/settings").header("Authorization", attendant)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/settings").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.printWidthMm").value(58))
                .andExpect(jsonPath("$.requireOpenCash").value(false));
        mvc.perform(get("/api/v1/settings").header("Authorization", attendant))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Checkout Novo"));
        Tenant otherTenant = tenants.save(Tenant.create("Outro", "outro-" + UUID.randomUUID().toString().substring(0, 8)));
        User otherAdmin = users.save(User.create(otherTenant, "Admin Outro", "outro@" + otherTenant.getSlug() + ".local", "hash", UserRole.ADMIN));
        mvc.perform(get("/api/v1/settings").header("Authorization", "Bearer " + tokens.createAccessToken(otherAdmin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Outro"))
                .andExpect(jsonPath("$.printWidthMm").value(80));
        mvc.perform(post("/api/v1/tabs/{id}/close", tabId).header("Authorization", attendant)
                .header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"payments\":[{\"method\":\"CASH\",\"amount\":20}]}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CASH_REGISTER_NOT_OPEN"));
        mvc.perform(post("/api/v1/tabs/{id}/close", tabId).header("Authorization", attendant)
                .header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"payments\":[{\"method\":\"PIX\",\"amount\":20}]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(20));
    }

    @Test void rollsBackWhenStockOrPaymentsAreInsufficient() throws Exception {
        mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"payments\":[{\"method\":\"PIX\",\"amount\":20}]}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CASH_REGISTER_NOT_OPEN"));
        mvc.perform(post("/api/v1/cash-register/open").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"openingAmount\":0}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"payments\":[{\"method\":\"PIX\",\"amount\":19}]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_PAYMENT_TOTAL"));
        product.setStockQuantity(BigDecimal.ONE);
        products.saveAndFlush(product);
        mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"payments\":[{\"method\":\"PIX\",\"amount\":20}]}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));
        assertThat(sales.count()).isEqualTo(0);
        assertThat(payments.count()).isEqualTo(0);
        assertThat(products.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualByComparingTo("1.000");
        mvc.perform(get("/api/v1/tabs/{id}",tabId).header("Authorization",admin))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test void inventoryEntryAdjustmentAndLowStockAreTenantScopedAndAdminOnly() throws Exception {
        mvc.perform(post("/api/v1/inventory/entries").header("Authorization",attendant)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":\""+product.getId()+"\",\"quantity\":2,\"reason\":\"Compra\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/inventory/entries").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":\""+product.getId()+"\",\"quantity\":2,\"cost\":8,\"reason\":\"Compra\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.newQuantity").value(7));
        mvc.perform(post("/api/v1/inventory/adjustments").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":\""+product.getId()+"\",\"newQuantity\":1,\"reason\":\"Contagem\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.newQuantity").value(1));
        mvc.perform(get("/api/v1/inventory?lowStock=true").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].productId").value(product.getId().toString()));
        mvc.perform(get("/api/v1/inventory/movements?productId="+product.getId()).header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
        assertThat(products.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualByComparingTo("1.000");
    }

    @Test void cashSupplyWithdrawalAndClosingPreserveReconciliation() throws Exception {
        mvc.perform(post("/api/v1/cash-register/open").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"openingAmount\":100}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/cash-register/supply").header("Authorization",attendant)
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":20,\"reason\":\"Troco\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/cash-register/supply").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":20,\"reason\":\"Troco\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.expectedAmount").value(120));
        mvc.perform(post("/api/v1/cash-register/withdrawal").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":130,\"reason\":\"Sangria\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INSUFFICIENT_CASH"));
        mvc.perform(post("/api/v1/cash-register/withdrawal").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":30,\"reason\":\"Sangria\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.expectedAmount").value(90));
        mvc.perform(post("/api/v1/cash-register/close").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"countedCash\":85}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"))
                .andExpect(jsonPath("$.differenceAmount").value(-5));
        mvc.perform(get("/api/v1/cash-register/history").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].movements.length()").value(3));
        mvc.perform(get("/api/v1/cash-register/history/page").header("Authorization",admin)
                        .param("page", "0").param("size", "20"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("CLOSED"));
    }

    @Test void onlyCashCanExceedTheSaleTotalAndChangeDoesNotInflateRegister() throws Exception {
        mvc.perform(post("/api/v1/cash-register/open").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"openingAmount\":100}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"payments\":[{\"method\":\"PIX\",\"amount\":25}]}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_PAYMENT_TOTAL"));
        mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"payments\":[{\"method\":\"CASH\",\"amount\":25,\"receivedAmount\":30}]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.payments[0].changeAmount").value(10));
        mvc.perform(get("/api/v1/cash-register/current").header("Authorization",admin))
                .andExpect(jsonPath("$.expectedAmount").value(120));
    }

    @Test void saleHistoryCancellationRestoresStockAndRefundsOnlyOnce() throws Exception {
        mvc.perform(post("/api/v1/cash-register/open").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"openingAmount\":100}"))
                .andExpect(status().isCreated());
        String result=mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"payments\":[{\"method\":\"CASH\",\"amount\":20,\"receivedAmount\":25}]}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String saleId=mapper.readTree(result).get("saleId").stringValue();
        mvc.perform(get("/api/v1/sales").header("Authorization",attendant)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/sales?search=1&method=CASH").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].paymentMethods[0]").value("CASH"));
        mvc.perform(get("/api/v1/sales/{id}",saleId).header("Authorization",attendant))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].productName").value("Suco"));
        mvc.perform(get("/api/v1/sales/by-tab/{id}",tabId).header("Authorization",attendant))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(saleId));
        mvc.perform(post("/api/v1/sales/{id}/cancel",saleId).header("Authorization",attendant)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Erro\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/sales/{id}/cancel",saleId).header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Pagamento estornado\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(post("/api/v1/sales/{id}/cancel",saleId).header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Outra vez\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SALE_ALREADY_CANCELLED"));
        assertThat(products.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualByComparingTo("5.000");
        mvc.perform(get("/api/v1/cash-register/current").header("Authorization",admin))
                .andExpect(jsonPath("$.expectedAmount").value(100))
                .andExpect(jsonPath("$.paymentSummary.methods[0].sales").value(20))
                .andExpect(jsonPath("$.paymentSummary.methods[0].refunds").value(20))
                .andExpect(jsonPath("$.paymentSummary.methods[0].net").value(0))
                .andExpect(jsonPath("$.movements.length()").value(3));
        mvc.perform(get("/api/v1/inventory/movements?productId="+product.getId()).header("Authorization",admin))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test void dashboardAndMvpReportsUseOnlyCompletedSalesFromTheTenant() throws Exception {
        mvc.perform(post("/api/v1/cash-register/open").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"openingAmount\":100}"))
                .andExpect(status().isCreated());
        String result=mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"payments\":[{\"method\":\"PIX\",\"amount\":5},{\"method\":\"CASH\",\"amount\":15,\"receivedAmount\":20}]}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String saleId=mapper.readTree(result).get("saleId").stringValue();
        mvc.perform(get("/api/v1/dashboard").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.salesToday").value(20))
                .andExpect(jsonPath("$.ordersToday").value(1))
                .andExpect(jsonPath("$.paymentSummary.CASH").value(15));
        mvc.perform(get("/api/v1/dashboard").header("Authorization",attendant))
                .andExpect(status().isOk()).andExpect(jsonPath("$.salesToday").doesNotExist());
        mvc.perform(get("/api/v1/reports/sales-summary").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.revenue").value(20))
                .andExpect(jsonPath("$.averageTicket").value(20));
        mvc.perform(get("/api/v1/reports/top-products").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.products[0].quantity").value(2));
        mvc.perform(get("/api/v1/reports/payment-methods").header("Authorization",admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(20));
        mvc.perform(get("/api/v1/reports/sales-summary").header("Authorization",attendant))
                .andExpect(status().isForbidden());

        String slug="other-"+UUID.randomUUID().toString().substring(0,8);
        Tenant other=tenants.save(Tenant.create("Outro",slug));
        User otherAdmin=users.save(User.create(other,"Outro","admin@"+slug+".local","hash",UserRole.ADMIN));
        String otherToken="Bearer "+tokens.createAccessToken(otherAdmin);
        mvc.perform(get("/api/v1/sales/{id}",saleId).header("Authorization",otherToken))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/sales/{id}/cancel",saleId).header("Authorization",otherToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Inválido\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/reports/sales-summary").header("Authorization",otherToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.revenue").value(0));

        mvc.perform(post("/api/v1/sales/{id}/cancel",saleId).header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Estorno\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/dashboard").header("Authorization",admin))
                .andExpect(jsonPath("$.salesToday").value(0));
        mvc.perform(get("/api/v1/reports/top-products").header("Authorization",admin))
                .andExpect(jsonPath("$.products.length()").value(0));
    }

    @Test void failedCashRefundLeavesSaleAndStockUntouched() throws Exception {
        mvc.perform(post("/api/v1/cash-register/open").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"openingAmount\":0}"))
                .andExpect(status().isCreated());
        String result=mvc.perform(post("/api/v1/tabs/{id}/close",tabId).header("Authorization",attendant)
                .header("Idempotency-Key",UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"payments\":[{\"method\":\"CASH\",\"amount\":20}]}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String saleId=mapper.readTree(result).get("saleId").stringValue();
        mvc.perform(post("/api/v1/cash-register/withdrawal").header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":20,\"reason\":\"Retirada\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/sales/{id}/cancel",saleId).header("Authorization",admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Estorno\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INSUFFICIENT_CASH"));
        mvc.perform(get("/api/v1/sales/{id}",saleId).header("Authorization",admin))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        assertThat(products.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualByComparingTo("3.000");
        mvc.perform(get("/api/v1/inventory/movements?productId="+product.getId()).header("Authorization",admin))
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}
