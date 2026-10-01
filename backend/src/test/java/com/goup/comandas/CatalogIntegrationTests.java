package com.goup.comandas;

import com.goup.comandas.auth.security.JwtTokenService;
import com.goup.comandas.category.repository.CategoryRepository;
import com.goup.comandas.customer.repository.CustomerRepository;
import com.goup.comandas.inventory.repository.InventoryMovementRepository;
import com.goup.comandas.product.repository.ProductRepository;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {"app.jwt.secret=test_secret_with_at_least_32_characters_123456", "logging.level.root=WARN"})
class CatalogIntegrationTests {
    @Container @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JwtTokenService tokens;
    @Autowired TenantRepository tenants;
    @Autowired UserRepository users;
    @Autowired CategoryRepository categories;
    @Autowired CustomerRepository customers;
    @Autowired ProductRepository products;
    @Autowired InventoryMovementRepository movements;

    private String admin;
    private String attendant;
    private String otherAdmin;

    @BeforeEach
    void setUp() {
        movements.deleteAll(); products.deleteAll(); categories.deleteAll(); customers.deleteAll(); users.deleteAll(); tenants.deleteAll();
        Tenant first = tenants.save(Tenant.create("Primeiro", "primeiro"));
        Tenant second = tenants.save(Tenant.create("Segundo", "segundo"));
        admin = bearer(users.save(User.create(first, "Admin", "admin@primeiro.local", "hash", UserRole.ADMIN)));
        attendant = bearer(users.save(User.create(first, "Atendente", "atendente@primeiro.local", "hash", UserRole.ATTENDANT)));
        otherAdmin = bearer(users.save(User.create(second, "Admin", "admin@segundo.local", "hash", UserRole.ADMIN)));
    }

    @Test
    void createsFiltersAndUpdatesCatalogWithAuditedInitialStock() throws Exception {
        String categoryId = createCategory(admin, "Bebidas");
        mvc.perform(post("/api/v1/categories").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"bebidas\",\"displayOrder\":1}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CATEGORY_NAME_EXISTS"));

        String productId = createProduct(admin, categoryId, "Coca-Cola", "COCA-1", "8.000");
        assertThat(movements.count()).isEqualTo(1);
        mvc.perform(get("/api/v1/products").header("Authorization", admin).param("search", "coca")
                        .param("categoryId", categoryId).param("lowStock", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/v1/products").header("Authorization", admin).param("search", "coca"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].name").value("Coca-Cola"))
                .andExpect(jsonPath("$.content[0].stockQuantity").value(8.000));
        mvc.perform(put("/api/v1/products/{id}", productId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(productBody(categoryId, "Coca Zero", "COCA-1", null)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stockQuantity").value(8.000));
        mvc.perform(patch("/api/v1/products/{id}/status", productId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/v1/products").header("Authorization", admin).param("active", "true"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void isolatesTenantsAndRestrictsMutationsToAdmin() throws Exception {
        String categoryId = createCategory(admin, "Lanches");
        String productId = createProduct(admin, categoryId, "X-Bacon", "XB-1", "2.000");
        mvc.perform(get("/api/v1/products/{id}", productId).header("Authorization", otherAdmin))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/products").header("Authorization", otherAdmin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(post("/api/v1/products").header("Authorization", otherAdmin).contentType(MediaType.APPLICATION_JSON)
                        .content(productBody(categoryId, "Intruso", "I-1", "1.000")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/products").header("Authorization", attendant).contentType(MediaType.APPLICATION_JSON)
                        .content(productBody(categoryId, "Novo", "N-1", "1.000")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/products/{id}", productId).header("Authorization", attendant))
                .andExpect(status().isOk());
    }

    @Test
    void validatesStockAndSku() throws Exception {
        String categoryId = createCategory(admin, "Porções");
        createProduct(admin, categoryId, "Fritas", "FRI-1", "5.000");
        mvc.perform(post("/api/v1/products").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content(productBody(categoryId, "Fritas 2", "fri-1", "1.000")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SKU_EXISTS"));
        mvc.perform(post("/api/v1/products").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content(productBody(categoryId, "Sem estoque", "SEM-1", "-1.000")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void keepsNamesUniqueWithinEachTenantOnCreateAndUpdate() throws Exception {
        String categoryId = createCategory(admin, "Bebidas");
        String otherCategoryId = createCategory(admin, "Lanches");
        mvc.perform(put("/api/v1/categories/{id}", otherCategoryId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" bebidas \",\"displayOrder\":1}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CATEGORY_NAME_EXISTS"));

        String productId = createProduct(admin, categoryId, "Coca-Cola", "COCA-1", "1.000");
        String otherProductId = createProduct(admin, categoryId, "Guaraná", "GUA-1", "1.000");
        mvc.perform(post("/api/v1/products").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content(productBody(categoryId, " coca-cola ", "COCA-2", "1.000")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PRODUCT_NAME_EXISTS"));
        mvc.perform(put("/api/v1/products/{id}", otherProductId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(productBody(categoryId, "COCA-COLA", "GUA-1", null)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PRODUCT_NAME_EXISTS"));
        mvc.perform(put("/api/v1/products/{id}", productId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(productBody(categoryId, " Coca-Cola ", "COCA-1", null)))
                .andExpect(status().isOk());

        String customerId = createCustomer(admin, "Maria");
        String otherCustomerId = createCustomer(admin, "Ana");
        mvc.perform(post("/api/v1/customers").header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" maria \"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CUSTOMER_NAME_EXISTS"));
        mvc.perform(put("/api/v1/customers/{id}", otherCustomerId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"MARIA\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("CUSTOMER_NAME_EXISTS"));
        mvc.perform(put("/api/v1/customers/{id}", customerId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" Maria \"}"))
                .andExpect(status().isOk());

        String secondTenantCategory = createCategory(otherAdmin, "Bebidas");
        createProduct(otherAdmin, secondTenantCategory, "Coca-Cola", "COCA-1", "1.000");
        createCustomer(otherAdmin, "Maria");
    }

    private String createCategory(String auth, String name) throws Exception {
        String json = mvc.perform(post("/api/v1/categories").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\",\"displayOrder\":1}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").stringValue();
    }

    private String createProduct(String auth, String categoryId, String name, String sku, String stock) throws Exception {
        String json = mvc.perform(post("/api/v1/products").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content(productBody(categoryId, name, sku, stock)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").stringValue();
    }

    private String createCustomer(String auth, String name) throws Exception {
        String json = mvc.perform(post("/api/v1/customers").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").stringValue();
    }

    private String productBody(String categoryId, String name, String sku, String stock) {
        return "{\"name\":\"" + name + "\",\"categoryId\":\"" + categoryId + "\",\"sku\":\"" + sku
                + "\",\"salePrice\":12.50,\"unit\":\"UNIT\",\"trackStock\":true,\"minimumStock\":3.000"
                + (stock == null ? "}" : ",\"initialStock\":" + stock + "}");
    }

    private String bearer(User user) { return "Bearer " + tokens.createAccessToken(user); }
}
