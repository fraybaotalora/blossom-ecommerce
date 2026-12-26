package com.blossom.ecommerce.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

/** Every test is rolled back, so the shared database keeps only the seed data. */
@Transactional
class ProductControllerIT extends AbstractIntegrationTest {

    private static final String PRODUCTS = "/api/products";
    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";
    // No product has this id, so the request never changes the shared data.
    private static final String UNKNOWN_PRODUCT = PRODUCTS + "/999999999";

    private static final String PHYSICAL_BODY = """
            {"type": "PHYSICAL", "name": "Desk lamp", "description": "Dimmable lamp", "category": "HOME",
             "price": 34.50, "stock": 4, "weight": 0.960}
            """;

    private static final String DIGITAL_BODY = """
            {"type": "DIGITAL", "name": "Guide", "description": "E-book", "category": "BOOKS",
             "price": 18.00, "downloadUrl": "%s"}
            """.formatted(DOWNLOAD_URL);

    private static final String REPLACEMENT_BODY = """
            {"type": "PHYSICAL", "name": "  Floor lamp  ", "description": "Tall lamp", "category": "ELECTRONICS",
             "price": 80, "stock": 2, "weight": 3.5}
            """;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ProductDatabaseService productDatabaseService;

    private String adminToken;
    private String customerToken;

    @BeforeEach
    void logIn() throws Exception {
        adminToken = tokenFor("admin@blossom.demo", "Admin123!");
        customerToken = tokenFor("customer@blossom.demo", "Customer123!");
    }

    @Test
    void createsAPhysicalProductAsAdministrator() throws Exception {
        MvcResult result = postProduct(PHYSICAL_BODY, adminToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("PHYSICAL"))
                .andExpect(jsonPath("$.name").value("Desk lamp"))
                .andExpect(jsonPath("$.description").value("Dimmable lamp"))
                .andExpect(jsonPath("$.category").value("HOME"))
                .andExpect(jsonPath("$.price").value(34.5))
                .andExpect(jsonPath("$.stock").value(4))
                .andExpect(jsonPath("$.weight").value(0.96))
                .andExpect(jsonPath("$.downloadUrl").doesNotExist())
                .andReturn();

        long id = idOf(result);
        assertThat(result.getResponse().getHeader(HttpHeaders.LOCATION)).isEqualTo(PRODUCTS + "/" + id);
    }

    @Test
    void storesThePhysicalProductWithItsFields() throws Exception {
        long id = idOf(postProduct(PHYSICAL_BODY, adminToken).andExpect(status().isCreated()).andReturn());

        Map<String, Object> row = row(id);
        assertThat(row.get("type")).isEqualTo("PHYSICAL");
        assertThat(row.get("name")).isEqualTo("Desk lamp");
        assertThat(row.get("category")).isEqualTo("HOME");
        assertThat(row.get("price")).isEqualTo(new BigDecimal("34.50"));
        assertThat(row.get("stock")).isEqualTo(4);
        assertThat(row.get("weight")).isEqualTo(new BigDecimal("0.960"));
        assertThat(row.get("download_url")).isNull();
        assertThat(row.get("active")).isEqualTo(true);
        assertThat(row.get("version")).isEqualTo(0L);
    }

    @Test
    void createsADigitalProductWithoutStockOrWeight() throws Exception {
        MvcResult result = postProduct(DIGITAL_BODY, adminToken)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("DIGITAL"))
                .andExpect(jsonPath("$.downloadUrl").value(DOWNLOAD_URL))
                .andExpect(jsonPath("$.stock").doesNotExist())
                .andExpect(jsonPath("$.weight").doesNotExist())
                .andReturn();

        Map<String, Object> row = row(idOf(result));
        assertThat(row.get("type")).isEqualTo("DIGITAL");
        assertThat(row.get("stock")).isNull();
        assertThat(row.get("weight")).isNull();
        assertThat(row.get("download_url")).isEqualTo(DOWNLOAD_URL);
    }

    @Test
    void hidesTheDownloadUrlFromAnonymousVisitors() throws Exception {
        long id = createDigitalProduct();

        mockMvc.perform(get(PRODUCTS + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("DIGITAL"))
                .andExpect(jsonPath("$.downloadUrl").doesNotExist());
    }

    @Test
    void hidesTheDownloadUrlFromCustomers() throws Exception {
        long id = createDigitalProduct();

        mockMvc.perform(withToken(get(PRODUCTS + "/" + id), customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downloadUrl").doesNotExist());
    }

    @Test
    void showsTheDownloadUrlToAdministrators() throws Exception {
        long id = createDigitalProduct();

        mockMvc.perform(withToken(get(PRODUCTS + "/" + id), adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downloadUrl").value(DOWNLOAD_URL));
    }

    @Test
    void rejectsAnInvalidTokenEvenOnAPublicRead() throws Exception {
        long id = createDigitalProduct();

        mockMvc.perform(withToken(get(PRODUCTS + "/" + id), "not-a-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void replacesEveryEditableField() throws Exception {
        long id = idOf(postProduct(PHYSICAL_BODY, adminToken).andReturn());

        putProduct(PRODUCTS + "/" + id, REPLACEMENT_BODY, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Floor lamp"))
                .andExpect(jsonPath("$.description").value("Tall lamp"))
                .andExpect(jsonPath("$.category").value("ELECTRONICS"))
                .andExpect(jsonPath("$.price").value(80.0))
                .andExpect(jsonPath("$.stock").value(2))
                .andExpect(jsonPath("$.weight").value(3.5));

        Map<String, Object> row = row(id);
        assertThat(row.get("name")).isEqualTo("Floor lamp");
        assertThat(row.get("description")).isEqualTo("Tall lamp");
        assertThat(row.get("category")).isEqualTo("ELECTRONICS");
        assertThat(row.get("price")).isEqualTo(new BigDecimal("80.00"));
        assertThat(row.get("stock")).isEqualTo(2);
        assertThat(row.get("weight")).isEqualTo(new BigDecimal("3.500"));
    }

    @Test
    void incrementsTheVersionOnEachChange() throws Exception {
        long id = idOf(postProduct(PHYSICAL_BODY, adminToken).andReturn());
        String renamed = REPLACEMENT_BODY.replace("Floor lamp", "Table lamp");

        putProduct(PRODUCTS + "/" + id, REPLACEMENT_BODY, adminToken).andExpect(status().isOk());
        putProduct(PRODUCTS + "/" + id, renamed, adminToken).andExpect(status().isOk());

        assertThat(row(id).get("version")).isEqualTo(2L);
    }

    @Test
    void clearsTheWeightWhenItIsOmittedFromTheUpdate() throws Exception {
        long id = idOf(postProduct(PHYSICAL_BODY, adminToken).andReturn());
        String withoutWeight = """
                {"type": "PHYSICAL", "name": "Desk lamp", "description": "Dimmable lamp", "category": "HOME",
                 "price": 34.50, "stock": 4}
                """;

        putProduct(PRODUCTS + "/" + id, withoutWeight, adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weight").doesNotExist());

        assertThat(row(id).get("weight")).isNull();
    }

    @Test
    void rejectsATypeChangeAndChangesNothing() throws Exception {
        long id = idOf(postProduct(PHYSICAL_BODY, adminToken).andReturn());
        String digitalBody = """
                {"type": "DIGITAL", "name": "Changed", "description": "Changed", "category": "BOOKS",
                 "price": 1, "downloadUrl": "%s"}
                """.formatted(DOWNLOAD_URL);

        putProduct(PRODUCTS + "/" + id, digitalBody, adminToken)
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("The type of a product cannot be changed"));

        Map<String, Object> row = row(id);
        assertThat(row.get("type")).isEqualTo("PHYSICAL");
        assertThat(row.get("name")).isEqualTo("Desk lamp");
        assertThat(row.get("download_url")).isNull();
        assertThat(row.get("version")).isEqualTo(0L);
    }

    @Test
    void returnsNotFoundWhenUpdatingAnUnknownProduct() throws Exception {
        putProduct(UNKNOWN_PRODUCT, REPLACEMENT_BODY, adminToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product not found"));
    }

    @Test
    void reportsEveryInvalidFieldOfAnUpdate() throws Exception {
        long id = idOf(postProduct(PHYSICAL_BODY, adminToken).andReturn());
        String invalidBody = """
                {"type": "PHYSICAL", "name": " ", "description": "Dimmable lamp", "category": "HOME",
                 "price": -1, "stock": 4}
                """;

        putProduct(PRODUCTS + "/" + id, invalidBody, adminToken)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("name", "price")))
                .andExpect(jsonPath("$.errors[?(@.field == 'price')].message",
                        containsInAnyOrder("must be greater than or equal to 0")));
    }

    @Test
    void deleteKeepsTheRowAsInactive() throws Exception {
        long id = idOf(postProduct(PHYSICAL_BODY, adminToken).andReturn());

        deleteProduct(PRODUCTS + "/" + id, adminToken).andExpect(status().isNoContent());

        Map<String, Object> row = row(id);
        assertThat(row.get("active")).isEqualTo(false);
        assertThat(row.get("name")).isEqualTo("Desk lamp");
    }

    @Test
    void aDeletedProductCannotBeRead() throws Exception {
        long id = idOf(postProduct(PHYSICAL_BODY, adminToken).andReturn());
        deleteProduct(PRODUCTS + "/" + id, adminToken).andExpect(status().isNoContent());

        mockMvc.perform(get(PRODUCTS + "/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product not found"));
    }

    @Test
    void aDeletedProductCannotBeUpdated() throws Exception {
        long id = idOf(postProduct(PHYSICAL_BODY, adminToken).andReturn());
        deleteProduct(PRODUCTS + "/" + id, adminToken).andExpect(status().isNoContent());

        putProduct(PRODUCTS + "/" + id, REPLACEMENT_BODY, adminToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product not found"));
    }

    @Test
    void deletingAProductTwiceIsNotFound() throws Exception {
        long id = idOf(postProduct(PHYSICAL_BODY, adminToken).andReturn());
        deleteProduct(PRODUCTS + "/" + id, adminToken).andExpect(status().isNoContent());

        deleteProduct(PRODUCTS + "/" + id, adminToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product not found"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "DELETE"})
    void writesWithoutATokenAreUnauthorizedAndChangeNothing(String method) throws Exception {
        long id = createPhysicalProduct();
        Map<String, Object> before = row(id);
        long productsBefore = countProducts();

        write(method, id, null)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        assertThat(row(id)).isEqualTo(before);
        assertThat(countProducts()).isEqualTo(productsBefore);
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "DELETE"})
    void writesAsACustomerAreForbiddenAndChangeNothing(String method) throws Exception {
        long id = createPhysicalProduct();
        Map<String, Object> before = row(id);
        long productsBefore = countProducts();

        write(method, id, customerToken)
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        assertThat(row(id)).isEqualTo(before);
        assertThat(countProducts()).isEqualTo(productsBefore);
    }

    @ParameterizedTest
    @MethodSource("bodiesThatCannotBeRead")
    void rejectsABodyThatCannotBeRead(String body) throws Exception {
        postProduct(body, adminToken)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    static Stream<String> bodiesThatCannotBeRead() {
        return Stream.of(
                "{\"type\": \"PHYSICAL\", \"name\": ",
                PHYSICAL_BODY.replace("\"HOME\"", "\"FOOD\""),
                PHYSICAL_BODY.replace("\"stock\": 4", "\"stock\": 2.5"),
                PHYSICAL_BODY.replace("\"HOME\"", "0"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "PUT", "DELETE"})
    void rejectsANonNumericId(String method) throws Exception {
        String path = PRODUCTS + "/abc";
        ResultActions result = switch (method) {
            case "GET" -> mockMvc.perform(get(path));
            case "PUT" -> putProduct(path, PHYSICAL_BODY, adminToken);
            default -> deleteProduct(path, adminToken);
        };

        result.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void rejectsAStaleVersionWhenTheProductChangedSinceItWasRead() {
        long id = productDatabaseService.save(PhysicalProduct.create("Desk lamp", "Dimmable lamp", Category.HOME,
                new BigDecimal("34.50"), 4, new BigDecimal("0.960"))).getId();
        flushAndClear();
        PhysicalProduct stale = physical(id);
        PhysicalProduct fresh = physical(id);
        fresh.change("Floor lamp", "Tall lamp", Category.ELECTRONICS, new BigDecimal("80"), 2, null);
        productDatabaseService.save(fresh);
        flushAndClear();
        assertThat(row(id).get("version")).isEqualTo(1L);

        stale.change("Table lamp", "Small lamp", Category.HOME, new BigDecimal("20"), 1, null);

        assertThatThrownBy(() -> productDatabaseService.save(stale))
                .isInstanceOf(OptimisticLockingFailureException.class);
    }

    @Test
    void documentsTheProductOperationsWithTheirSecurity() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                // Reading is public, so the operation overrides the global requirement of a token.
                .andExpect(jsonPath("$.paths['/api/products/{id}'].get.security").isEmpty())
                // Writes keep the global requirement, so the operations do not repeat it.
                .andExpect(jsonPath("$.paths['/api/products'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/products/{id}'].put.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/products/{id}'].delete.security").doesNotExist());
    }

    private ResultActions postProduct(String body, String token) throws Exception {
        return mockMvc.perform(withToken(MockMvcRequestBuilders.post(PRODUCTS)
                .contentType(MediaType.APPLICATION_JSON).content(body), token));
    }

    private ResultActions putProduct(String path, String body, String token) throws Exception {
        return mockMvc.perform(withToken(MockMvcRequestBuilders.put(path)
                .contentType(MediaType.APPLICATION_JSON).content(body), token));
    }

    private ResultActions deleteProduct(String path, String token) throws Exception {
        return mockMvc.perform(withToken(MockMvcRequestBuilders.delete(path), token));
    }

    /** Sends a write to the product with the given id. POST creates a product, so it ignores the id. */
    private ResultActions write(String method, long id, String token) throws Exception {
        return switch (method) {
            case "POST" -> postProduct(PHYSICAL_BODY, token);
            case "PUT" -> putProduct(PRODUCTS + "/" + id, PHYSICAL_BODY, token);
            case "DELETE" -> deleteProduct(PRODUCTS + "/" + id, token);
            default -> throw new IllegalArgumentException(method);
        };
    }

    private long createPhysicalProduct() throws Exception {
        return idOf(postProduct(PHYSICAL_BODY, adminToken).andExpect(status().isCreated()).andReturn());
    }

    private long createDigitalProduct() throws Exception {
        return idOf(postProduct(DIGITAL_BODY, adminToken).andExpect(status().isCreated()).andReturn());
    }

    private String tokenFor(String email, String password) throws Exception {
        String body = """
                {"email": "%s", "password": "%s"}
                """.formatted(email, password);
        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private static long idOf(MvcResult result) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder builder, String token) {
        return token == null ? builder : builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private PhysicalProduct physical(long id) {
        return (PhysicalProduct) productDatabaseService.findActiveById(id).orElseThrow();
    }

    /** Flushes and clears first, so the row is read from the database and not from the persistence context. */
    private Map<String, Object> row(long id) {
        flushAndClear();
        return jdbcTemplate.queryForMap(
                "SELECT type, name, description, category, price, stock, weight, download_url, active, version "
                        + "FROM products WHERE id = ?", id);
    }

    private long countProducts() {
        flushAndClear();
        return jdbcTemplate.queryForObject("SELECT count(*) FROM products", Long.class);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
