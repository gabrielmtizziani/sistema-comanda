package com.goup.comandas;

import com.goup.comandas.auth.security.JwtTokenService;
import com.goup.comandas.category.entity.Category;
import com.goup.comandas.category.repository.CategoryRepository;
import com.goup.comandas.product.entity.Product;
import com.goup.comandas.product.entity.ProductUnit;
import com.goup.comandas.product.repository.ProductRepository;
import com.goup.comandas.tenant.entity.Tenant;
import com.goup.comandas.tenant.repository.TenantRepository;
import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.entity.UserRole;
import com.goup.comandas.user.repository.UserRepository;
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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = "app.jwt.secret=test_secret_with_at_least_32_characters_123456")
class TabFlowIntegrationTests {
    @Container @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JwtTokenService tokens;
    @Autowired TenantRepository tenants;
    @Autowired UserRepository users;
    @Autowired CategoryRepository categories;
    @Autowired ProductRepository products;

    @Test
    void opensSequentialTabsAndProtectsTableOccupancy() throws Exception {
        Fixture fixture = fixture("primeiro");
        String table = createTable(fixture.admin, 1);
        String customer = createCustomer(fixture.attendant, "João");
        String first = openTab(fixture.attendant, customer, table);
        mvc.perform(get("/api/v1/tabs/{id}", first).header("Authorization", fixture.admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.tableNumber").value(1)).andExpect(jsonPath("$.customerName").value("João"));
        mvc.perform(post("/api/v1/tabs").header("Authorization", fixture.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tableId\":\"" + table + "\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TABLE_OCCUPIED"));
        String second = openTab(fixture.attendant, null, null);
        mvc.perform(get("/api/v1/tabs/{id}", second).header("Authorization", fixture.admin))
                .andExpect(jsonPath("$.number").value(2));
        mvc.perform(get("/api/v1/tabs").header("Authorization", fixture.admin).param("status", "OPEN"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(post("/api/v1/tabs/{id}/cancel", first).header("Authorization", fixture.admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Pedido desistiu\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(get("/api/v1/tables/{id}", table).header("Authorization", fixture.admin))
                .andExpect(jsonPath("$.status").value("FREE"));
        String third = openTab(fixture.attendant, null, table);
        mvc.perform(get("/api/v1/tabs/{id}", third).header("Authorization", fixture.admin))
                .andExpect(jsonPath("$.number").value(3));
    }

    @Test
    void snapshotsPricesRecalculatesAndRestrictsDiscount() throws Exception {
        Fixture fixture = fixture("lanches");
        String tab = openTab(fixture.attendant, null, null);
        UUID productId = fixture.product.getId();
        String added = mvc.perform(post("/api/v1/tabs/{id}/items", tab).header("Authorization", fixture.attendant)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"" + productId + "\",\"quantity\":2,\"notes\":\"Sem gelo\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.subtotal").value(25.00))
                .andExpect(jsonPath("$.items[0].unitPrice").value(12.50))
                .andReturn().getResponse().getContentAsString();
        String itemId = mapper.readTree(added).get("items").get(0).get("id").stringValue();
        fixture.product.update(fixture.category, "Água", null, null, new BigDecimal("20.00"), null, ProductUnit.UNIT, false, BigDecimal.ZERO);
        products.saveAndFlush(fixture.product);
        mvc.perform(patch("/api/v1/tabs/{id}/items/{itemId}", tab, itemId).header("Authorization", fixture.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":3,\"notes\":\"Gelada\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(37.50));
        mvc.perform(post("/api/v1/tabs/{id}/discount", tab).header("Authorization", fixture.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"PERCENTAGE\",\"value\":10}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/tabs/{id}/discount", tab).header("Authorization", fixture.admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"PERCENTAGE\",\"value\":10}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.discountAmount").value(3.75))
                .andExpect(jsonPath("$.total").value(33.75));
        mvc.perform(post("/api/v1/tabs/{id}/items/{itemId}/cancel", tab, itemId).header("Authorization", fixture.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Cliente mudou de ideia\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0.00))
                .andExpect(jsonPath("$.items[0].status").value("CANCELLED"));
    }

    @Test
    void rejectsCrossTenantReferences() throws Exception {
        Fixture first = fixture("um");
        Fixture second = fixture("dois");
        String table = createTable(first.admin, 7);
        String tab = openTab(first.attendant, null, table);
        mvc.perform(get("/api/v1/tabs/{id}", tab).header("Authorization", second.admin)).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/tabs").header("Authorization", second.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tableId\":\"" + table + "\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/tabs/{id}/items", tab).header("Authorization", second.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"productId\":\"" + first.product.getId() + "\",\"quantity\":1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void transfersOnlyToFreeTablesAndValidatesFixedDiscount() throws Exception {
        Fixture fixture = fixture("transferencia");
        String firstTable = createTable(fixture.admin, 1);
        String secondTable = createTable(fixture.admin, 2);
        String occupiedTab = openTab(fixture.attendant, null, secondTable);
        String tab = openTab(fixture.attendant, null, firstTable);
        mvc.perform(post("/api/v1/tabs/{id}/transfer-table", tab).header("Authorization", fixture.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tableId\":\"" + secondTable + "\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TABLE_OCCUPIED"));
        mvc.perform(post("/api/v1/tabs/{id}/transfer-table", tab).header("Authorization", fixture.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tableId\":null}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tableId").doesNotExist());
        mvc.perform(get("/api/v1/tables/{id}", firstTable).header("Authorization", fixture.admin))
                .andExpect(jsonPath("$.status").value("FREE"));
        mvc.perform(post("/api/v1/tabs/{id}/discount", tab).header("Authorization", fixture.admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"FIXED\",\"value\":5}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_DISCOUNT"));
        mvc.perform(post("/api/v1/tabs/{id}/wait-payment", tab).header("Authorization", fixture.attendant))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TAB_EMPTY"));
        mvc.perform(get("/api/v1/tabs/{id}", occupiedTab).header("Authorization", fixture.admin))
                .andExpect(jsonPath("$.tableNumber").value(2));
    }

    @Test
    void reopensWaitingTabForNewItemsWithoutReleasingTable() throws Exception {
        Fixture fixture = fixture("reabrir");
        Fixture other = fixture("outro_reabrir");
        String table = createTable(fixture.admin, 15);
        String tab = openTab(fixture.attendant, null, table);
        mvc.perform(post("/api/v1/tabs/{id}/reopen", tab).header("Authorization", fixture.attendant))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TAB_NOT_WAITING_PAYMENT"));
        mvc.perform(post("/api/v1/tabs/{id}/items", tab).header("Authorization", fixture.attendant)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"" + fixture.product.getId() + "\",\"quantity\":1}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(12.50));
        mvc.perform(post("/api/v1/tabs/{id}/wait-payment", tab).header("Authorization", fixture.attendant))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("WAITING_PAYMENT"));
        mvc.perform(post("/api/v1/tabs/{id}/items", tab).header("Authorization", fixture.attendant)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"" + fixture.product.getId() + "\",\"quantity\":1}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TAB_NOT_OPEN"));
        mvc.perform(post("/api/v1/tabs/{id}/reopen", tab).header("Authorization", other.admin))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/tabs/{id}/reopen", tab).header("Authorization", fixture.attendant))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.total").value(12.50));
        mvc.perform(get("/api/v1/tables/{id}", table).header("Authorization", fixture.admin))
                .andExpect(jsonPath("$.status").value("OCCUPIED"));
        mvc.perform(post("/api/v1/tabs/{id}/items", tab).header("Authorization", fixture.attendant)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":\"" + fixture.product.getId() + "\",\"quantity\":1}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(25.00));
    }

    @Test
    void allocatesDistinctNumbersUnderConcurrentOpens() throws Exception {
        Fixture fixture = fixture("concorrencia");
        List<Future<String>> futures = new ArrayList<>();
        try (var executor = Executors.newFixedThreadPool(6)) {
            for (int i = 0; i < 6; i++) futures.add(executor.submit(() -> openTab(fixture.attendant, null, null)));
            for (Future<String> future : futures) assertThat(future.get()).isNotBlank();
        }
        mvc.perform(get("/api/v1/tabs").header("Authorization", fixture.admin).param("size", "20"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(6));
    }

    @Test
    void managesCustomerAndTableLifecycleWithoutCrossTenantAccess() throws Exception {
        Fixture first = fixture("cadastros");
        Fixture second = fixture("isolado");
        String customer = createCustomer(first.attendant, "Maria");
        mvc.perform(put("/api/v1/customers/{id}", customer).header("Authorization", first.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Maria Silva\",\"phone\":\"11999999999\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Maria Silva"));
        mvc.perform(patch("/api/v1/customers/{id}/status", customer).header("Authorization", first.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/customers/{id}/status", customer).header("Authorization", first.admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(post("/api/v1/tabs").header("Authorization", first.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"customerId\":\"" + customer + "\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("CUSTOMER_INACTIVE"));
        mvc.perform(get("/api/v1/customers/{id}", customer).header("Authorization", second.admin)).andExpect(status().isNotFound());

        String table = createTable(first.admin, 9);
        mvc.perform(post("/api/v1/tables").header("Authorization", first.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"number\":10}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/tables").header("Authorization", first.admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"number\":9}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TABLE_NUMBER_EXISTS"));
        mvc.perform(put("/api/v1/tables/{id}", table).header("Authorization", first.admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"number\":10,\"name\":\"Varanda\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Varanda"));
        mvc.perform(patch("/api/v1/tables/{id}/status", table).header("Authorization", first.admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"RESERVED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESERVED"));
        mvc.perform(post("/api/v1/tabs").header("Authorization", first.attendant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"tableId\":\"" + table + "\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TABLE_OCCUPIED"));
        mvc.perform(get("/api/v1/tables/{id}", table).header("Authorization", second.admin)).andExpect(status().isNotFound());
    }

    private Fixture fixture(String slug) {
        Tenant tenant = tenants.save(Tenant.create(slug, slug));
        User admin = users.save(User.create(tenant, "Admin", "admin@" + slug + ".local", "hash", UserRole.ADMIN));
        User attendant = users.save(User.create(tenant, "Atendente", "atendente@" + slug + ".local", "hash", UserRole.ATTENDANT));
        Category category = categories.save(new Category(tenant.getId(), "Bebidas", 1));
        Product product = new Product(tenant.getId(), category);
        product.update(category, "Água", null, null, new BigDecimal("12.50"), null, ProductUnit.UNIT, false, BigDecimal.ZERO);
        products.saveAndFlush(product);
        return new Fixture(bearer(admin), bearer(attendant), category, product);
    }
    private String createTable(String auth, int number) throws Exception {
        String body = mvc.perform(post("/api/v1/tables").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"number\":" + number + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("id").stringValue();
    }
    private String createCustomer(String auth, String name) throws Exception {
        String body = mvc.perform(post("/api/v1/customers").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("id").stringValue();
    }
    private String openTab(String auth, String customerId, String tableId) throws Exception {
        String body = "{\"customerId\":" + (customerId == null ? "null" : "\"" + customerId + "\"")
                + ",\"tableId\":" + (tableId == null ? "null" : "\"" + tableId + "\"") + "}";
        String result = mvc.perform(post("/api/v1/tabs").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(result).get("id").stringValue();
    }
    private String bearer(User user) { return "Bearer " + tokens.createAccessToken(user); }
    private record Fixture(String admin, String attendant, Category category, Product product) {}
}
