package com.blossom.ecommerce.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

/** Every test is rolled back, so the shared database keeps only the seed data. */
@Transactional
class OrderControllerIT extends AbstractIntegrationTest {

    private static final String ORDERS = "/api/orders";
    private static final String HISTORY = "/api/orders/me";
    private static final String PRODUCTS = "/api/products";
    private static final String CUSTOMER_EMAIL = "customer@blossom.demo";
    private static final String ADMIN_EMAIL = "admin@blossom.demo";
    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";
    private static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    private static final String KEY_REUSED_DETAIL = "The Idempotency-Key was already used for an order with "
            + "different products or quantities";
    private static final String KEY_MISSING_DETAIL = "Required header 'Idempotency-Key' is not present.";
    // No product has this id, so the request never changes the shared data.
    private static final long UNKNOWN_PRODUCT = 999_999_999L;
    private static final String REPLACEMENT_BODY = """
            {"type": "PHYSICAL", "name": "Floor lamp", "description": "Tall lamp", "category": "ELECTRONICS",
             "price": 80, "stock": 2, "weight": 3.5}
            """;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ProductDatabaseService productDatabaseService;

    @Autowired
    private ObjectMapper objectMapper;

    private String customerToken;
    private String adminToken;
    private long customerId;
    private long adminId;

    @BeforeEach
    void logIn() throws Exception {
        customerToken = tokenFor(CUSTOMER_EMAIL, "Customer123!");
        adminToken = tokenFor(ADMIN_EMAIL, "Admin123!");
        customerId = userId(CUSTOMER_EMAIL);
        adminId = userId(ADMIN_EMAIL);
    }

    @Test
    void placesAnOrderWithAPhysicalAndADigitalProductAndReturnsIt() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);
        long guide = digitalProduct("Guide", "18.00");

        ResultActions result = placeOrder(customerToken, item(lamp, 2), item(guide, 1));

        result.andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].productId").value(lamp))
                .andExpect(jsonPath("$.items[0].productName").value("Desk lamp"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(34.5))
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.items[0].subtotal").value(69.0))
                .andExpect(jsonPath("$.items[1].productId").value(guide))
                .andExpect(jsonPath("$.items[1].productName").value("Guide"))
                .andExpect(jsonPath("$.items[1].unitPrice").value(18.0))
                .andExpect(jsonPath("$.items[1].quantity").value(1))
                .andExpect(jsonPath("$.items[1].subtotal").value(18.0))
                .andExpect(jsonPath("$.total").value(87.0));
    }

    @Test
    void storesTheOrderAndItsItemsAndTakesTheUnitsFromTheStock() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);
        long guide = digitalProduct("Guide", "18.00");

        MvcResult result = placeOrder(customerToken, item(lamp, 2), item(guide, 1))
                .andExpect(status().isCreated())
                .andReturn();
        long orderId = orderIdOf(result);
        flushAndClear();

        assertThat(jdbcTemplate.queryForObject("SELECT user_id FROM orders WHERE id = ?", Long.class, orderId))
                .isEqualTo(customerId);
        assertThat(jdbcTemplate.queryForList(
                "SELECT product_id, product_name, unit_price, quantity FROM order_items WHERE order_id = ? ORDER BY id",
                orderId))
                .satisfiesExactly(
                        row -> {
                            assertThat(row.get("product_id")).isEqualTo(lamp);
                            assertThat(row.get("product_name")).isEqualTo("Desk lamp");
                            assertThat(row.get("unit_price")).isEqualTo(new BigDecimal("34.50"));
                            assertThat(row.get("quantity")).isEqualTo(2);
                        },
                        row -> {
                            assertThat(row.get("product_id")).isEqualTo(guide);
                            assertThat(row.get("product_name")).isEqualTo("Guide");
                            assertThat(row.get("unit_price")).isEqualTo(new BigDecimal("18.00"));
                            assertThat(row.get("quantity")).isEqualTo(1);
                        });
        assertThat(stockOf(lamp)).isEqualTo(2);
        assertThat(stockOf(guide)).isNull();
        assertThat(jdbcTemplate.queryForObject("SELECT created_at FROM orders WHERE id = ?", Timestamp.class, orderId)
                .toInstant()).isEqualTo(Instant.parse(JsonPath.read(result.getResponse().getContentAsString(),
                        "$.createdAt")));
    }

    @Test
    void ignoresThePriceNameAndUserSentByTheClient() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);
        String body = """
                {"userId": %d, "items": [{"productId": %d, "quantity": 1, "unitPrice": 0.01,
                 "productName": "Forged name", "price": 0}]}
                """.formatted(adminId, lamp);

        MvcResult result = mockMvc.perform(withToken(post(ORDERS).contentType(MediaType.APPLICATION_JSON)
                        .header(IDEMPOTENCY_KEY, UUID.randomUUID()).content(body), customerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].productName").value("Desk lamp"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(34.5))
                .andExpect(jsonPath("$.total").value(34.5))
                .andReturn();

        flushAndClear();
        assertThat(jdbcTemplate.queryForObject("SELECT user_id FROM orders WHERE id = ?", Long.class,
                orderIdOf(result))).isEqualTo(customerId);
    }

    @Test
    void anAdministratorCanBuyLikeACustomer() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);

        MvcResult result = placeOrder(adminToken, item(lamp, 1))
                .andExpect(status().isCreated())
                .andReturn();

        flushAndClear();
        assertThat(jdbcTemplate.queryForObject("SELECT user_id FROM orders WHERE id = ?", Long.class,
                orderIdOf(result))).isEqualTo(adminId);
        assertThat(stockOf(lamp)).isEqualTo(3);
    }

    @Test
    void notEnoughStockReturnsConflictWithTheExactDetailAndChangesNothing() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);

        placeOrder(customerToken, item(lamp, 5))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(
                        "Not enough stock of \"Desk lamp\" (product " + lamp + "). Units available: 4"));

        flushAndClear();
        assertThat(stockOf(lamp)).isEqualTo(4);
        assertThat(countOrdersOf(customerId)).isZero();
    }

    @Test
    void anUnknownProductReturnsConflictWithTheExactDetail() throws Exception {
        placeOrder(customerToken, item(UNKNOWN_PRODUCT, 1))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Product " + UNKNOWN_PRODUCT + " is not available"));
    }

    @Test
    void aDeletedProductReturnsConflictWithTheExactDetailAndIsNotSold() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);
        mockMvc.perform(withToken(MockMvcRequestBuilders.delete(PRODUCTS + "/" + lamp), adminToken))
                .andExpect(status().isNoContent());

        placeOrder(customerToken, item(lamp, 1))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Product " + lamp + " is not available"));

        flushAndClear();
        assertThat(stockOf(lamp)).isEqualTo(4);
    }

    @Test
    void anEmptyListIsRejectedAsProblemDetail() throws Exception {
        placeOrder(customerToken)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("items"))
                .andExpect(jsonPath("$.errors[0].message").value("size must be between 1 and 50"));
    }

    @Test
    void aRepeatedProductIsRejectedAsProblemDetail() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);

        placeOrder(customerToken, item(lamp, 1), item(lamp, 2))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("items"))
                .andExpect(jsonPath("$.errors[0].message").value(
                        "must not repeat a product; send each product once with its total quantity"));
    }

    @Test
    void aQuantityOfZeroIsRejectedAsProblemDetailWithTheIndexOfTheItem() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);
        long guide = digitalProduct("Guide", "18.00");

        placeOrder(customerToken, item(lamp, 1), item(guide, 0))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("items[1].quantity"))
                .andExpect(jsonPath("$.errors[0].message").value("must be greater than or equal to 1"));
    }

    @ParameterizedTest
    @CsvSource({"POST, /api/orders", "GET, /api/orders/me"})
    void requestsWithoutATokenAreUnauthorized(String method, String path) throws Exception {
        MockHttpServletRequestBuilder builder = "POST".equals(method)
                ? post(path).contentType(MediaType.APPLICATION_JSON).content("{\"items\": [" + item(1L, 1) + "]}")
                : get(path);

        mockMvc.perform(builder)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void historyListsOnlyTheOrdersOfTheUserOfTheToken() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 10);
        long customerOrder = orderIdOf(placeOrder(customerToken, item(lamp, 1)).andReturn());
        long adminOrder = orderIdOf(placeOrder(adminToken, item(lamp, 2)).andReturn());

        mockMvc.perform(withToken(get(HISTORY), customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(customerOrder));
        mockMvc.perform(withToken(get(HISTORY), adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(adminOrder));
    }

    @Test
    void historyIsSortedNewestFirst() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 10);
        long oldest = orderIdOf(placeOrder(customerToken, item(lamp, 1)).andReturn());
        long newest = orderIdOf(placeOrder(customerToken, item(lamp, 1)).andReturn());
        long middle = orderIdOf(placeOrder(customerToken, item(lamp, 1)).andReturn());
        Instant base = Instant.parse("2026-01-01T00:00:00Z");
        setCreatedAt(oldest, base);
        setCreatedAt(middle, base.plusSeconds(3600));
        setCreatedAt(newest, base.plusSeconds(7200));

        assertThat(historyIds(customerToken, 0, 20)).containsExactly(newest, middle, oldest);
    }

    @Test
    void ordersWithTheSameCreationTimeAreListedByHighestIdFirst() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 10);
        long first = orderIdOf(placeOrder(customerToken, item(lamp, 1)).andReturn());
        long second = orderIdOf(placeOrder(customerToken, item(lamp, 1)).andReturn());
        Instant sameTime = Instant.parse("2026-01-01T00:00:00Z");
        setCreatedAt(first, sameTime);
        setCreatedAt(second, sameTime);

        assertThat(historyIds(customerToken, 0, 20)).containsExactly(Math.max(first, second),
                Math.min(first, second));
    }

    @Test
    void historyIsPaginatedWithTotals() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 10);
        long oldest = orderIdOf(placeOrder(customerToken, item(lamp, 1)).andReturn());
        long middle = orderIdOf(placeOrder(customerToken, item(lamp, 1)).andReturn());
        long newest = orderIdOf(placeOrder(customerToken, item(lamp, 1)).andReturn());
        Instant base = Instant.parse("2026-01-01T00:00:00Z");
        setCreatedAt(oldest, base);
        setCreatedAt(middle, base.plusSeconds(60));
        setCreatedAt(newest, base.plusSeconds(120));

        mockMvc.perform(withToken(get(HISTORY).param("page", "0").param("size", "2"), customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));
        assertThat(historyIds(customerToken, 0, 2)).containsExactly(newest, middle);
        assertThat(historyIds(customerToken, 1, 2)).containsExactly(oldest);
    }

    @Test
    void historyIsEmptyForAUserWithoutOrders() throws Exception {
        mockMvc.perform(withToken(get(HISTORY), customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void historyRepeatsTheContentOfThePlacedOrderExactlyIncludingItsCreationTime() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 10);
        long guide = digitalProduct("Guide", "18.00");
        MvcResult placed = placeOrder(customerToken, item(lamp, 2), item(guide, 1))
                .andExpect(status().isCreated())
                .andReturn();

        flushAndClear();
        MvcResult history = mockMvc.perform(withToken(get(HISTORY), customerToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode placedOrder = objectMapper.readTree(placed.getResponse().getContentAsString());
        JsonNode listed = objectMapper.readTree(history.getResponse().getContentAsString()).get("content").get(0);
        assertThat(listed).isEqualTo(placedOrder);
    }

    @Test
    void historyStillShowsTheNameAndPriceOfTheMomentAfterTheProductIsEditedAndDeleted() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 10);
        MvcResult placed = placeOrder(customerToken, item(lamp, 2)).andExpect(status().isCreated()).andReturn();
        mockMvc.perform(withToken(MockMvcRequestBuilders.put(PRODUCTS + "/" + lamp)
                        .contentType(MediaType.APPLICATION_JSON).content(REPLACEMENT_BODY), adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(withToken(MockMvcRequestBuilders.delete(PRODUCTS + "/" + lamp), adminToken))
                .andExpect(status().isNoContent());

        flushAndClear();
        mockMvc.perform(withToken(get(HISTORY), customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(orderIdOf(placed)))
                .andExpect(jsonPath("$.content[0].items[0].productId").value(lamp))
                .andExpect(jsonPath("$.content[0].items[0].productName").value("Desk lamp"))
                .andExpect(jsonPath("$.content[0].items[0].unitPrice").value(34.5))
                .andExpect(jsonPath("$.content[0].items[0].subtotal").value(69.0))
                .andExpect(jsonPath("$.content[0].total").value(69.0));
    }

    @Test
    void documentsBothOperationsAsProtectedByTheGlobalToken() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/orders'].post.summary").value("Place an order"))
                .andExpect(jsonPath("$.paths['/api/orders'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/orders/me'].get.summary").value("List my orders"))
                .andExpect(jsonPath("$.paths['/api/orders/me'].get.security").doesNotExist());
    }

    @Test
    void replayWithTheSameKeyReturnsTheSameOrderAndTakesTheStockOnce() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);
        long guide = digitalProduct("Guide", "18.00");
        String key = UUID.randomUUID().toString();

        MvcResult first = placeOrderWithKey(customerToken, key, item(lamp, 2), item(guide, 1))
                .andExpect(status().isCreated())
                .andReturn();
        MvcResult replay = placeOrderWithKey(customerToken, key, item(lamp, 2), item(guide, 1))
                .andExpect(status().isCreated())
                .andReturn();

        flushAndClear();
        assertThat(objectMapper.readTree(replay.getResponse().getContentAsString()))
                .isEqualTo(objectMapper.readTree(first.getResponse().getContentAsString()));
        assertThat(orderIdOf(replay)).isEqualTo(orderIdOf(first));
        assertThat(countOrdersOf(customerId)).isEqualTo(1);
        assertThat(stockOf(lamp)).isEqualTo(2);
    }

    @Test
    void replayWithTheItemsInAnotherOrderAndTheKeyInUpperCaseReturnsTheOriginalOrder() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);
        long guide = digitalProduct("Guide", "18.00");
        String key = UUID.randomUUID().toString();
        long original = orderIdOf(placeOrderWithKey(customerToken, key, item(lamp, 2), item(guide, 1))
                .andExpect(status().isCreated())
                .andReturn());

        MvcResult replay = placeOrderWithKey(customerToken, key.toUpperCase(Locale.ROOT),
                item(guide, 1), item(lamp, 2))
                .andExpect(status().isCreated())
                .andReturn();

        flushAndClear();
        assertThat(orderIdOf(replay)).isEqualTo(original);
        assertThat(countOrdersOf(customerId)).isEqualTo(1);
        assertThat(stockOf(lamp)).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"edited", "deleted", "soldOut"})
    void replayAfterTheProductIsEditedDeletedOrSoldOutReturnsTheOriginalOrder(String change) throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 2);
        String key = UUID.randomUUID().toString();
        long original = orderIdOf(placeOrderWithKey(customerToken, key, item(lamp, 2))
                .andExpect(status().isCreated())
                .andReturn());
        changeProduct(change, lamp);

        placeOrderWithKey(customerToken, key, item(lamp, 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(original))
                .andExpect(jsonPath("$.items[0].productName").value("Desk lamp"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(34.5))
                .andExpect(jsonPath("$.total").value(69.0));

        flushAndClear();
        assertThat(countOrdersOf(customerId)).isEqualTo(1);
    }

    @Test
    void anotherQuantityWithTheSameKeyIsRejectedWith422AndPlacesNothing() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);
        String key = UUID.randomUUID().toString();
        placeOrderWithKey(customerToken, key, item(lamp, 2)).andExpect(status().isCreated());

        assertKeyReused(placeOrderWithKey(customerToken, key, item(lamp, 1)), lamp);
    }

    @Test
    void anotherProductWithTheSameKeyIsRejectedWith422AndPlacesNothing() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);
        long guide = digitalProduct("Guide", "18.00");
        String key = UUID.randomUUID().toString();
        placeOrderWithKey(customerToken, key, item(lamp, 2)).andExpect(status().isCreated());

        assertKeyReused(placeOrderWithKey(customerToken, key, item(guide, 2)), lamp);
    }

    @Test
    void theSameKeyOfTwoUsersGivesEachOneItsOwnOrder() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 10);
        String key = UUID.randomUUID().toString();
        long customerOrder = orderIdOf(placeOrderWithKey(customerToken, key, item(lamp, 1))
                .andExpect(status().isCreated())
                .andReturn());
        long adminOrder = orderIdOf(placeOrderWithKey(adminToken, key, item(lamp, 2))
                .andExpect(status().isCreated())
                .andReturn());

        assertThat(adminOrder).isNotEqualTo(customerOrder);
        placeOrderWithKey(customerToken, key, item(lamp, 1))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(customerOrder));
        placeOrderWithKey(adminToken, key, item(lamp, 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(adminOrder));

        flushAndClear();
        assertThat(countOrdersOf(customerId)).isEqualTo(1);
        assertThat(countOrdersOf(adminId)).isEqualTo(1);
        assertThat(stockOf(lamp)).isEqualTo(7);
    }

    @Test
    void theSameKeyWorksOnceThereIsStockAfterAStockConflict() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 1);
        String key = UUID.randomUUID().toString();
        placeOrderWithKey(customerToken, key, item(lamp, 2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "Not enough stock of \"Desk lamp\" (product " + lamp + "). Units available: 1"));
        flushAndClear();
        assertThat(countOrdersOf(customerId)).isZero();

        jdbcTemplate.update("UPDATE products SET stock = 5 WHERE id = ?", lamp);
        flushAndClear();
        placeOrderWithKey(customerToken, key, item(lamp, 2))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.items[0].quantity").value(2));

        flushAndClear();
        assertThat(countOrdersOf(customerId)).isEqualTo(1);
        assertThat(stockOf(lamp)).isEqualTo(3);
    }

    @Test
    void aRequestWithoutAKeyIsRejectedWith400AndPlacesNothing() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);

        assertKeyRejected(mockMvc.perform(withToken(post(ORDERS).contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\": [" + item(lamp, 1) + "]}"), customerToken)), KEY_MISSING_DETAIL, lamp);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void anEmptyKeyCountsAsMissing(String key) throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);

        assertKeyRejected(placeOrderWithKey(customerToken, key, item(lamp, 1)), KEY_MISSING_DETAIL, lamp);
    }

    @Test
    void aKeyThatIsNotAUuidIsRejectedWith400AndPlacesNothing() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);

        assertKeyRejected(placeOrderWithKey(customerToken, "not-a-uuid", item(lamp, 1)),
                "Failed to convert 'Idempotency-Key' with value: 'not-a-uuid'", lamp);
    }

    @Test
    void equalPurchasesWithDifferentKeysPlaceTwoOrders() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);

        long first = orderIdOf(placeOrder(customerToken, item(lamp, 1))
                .andExpect(status().isCreated())
                .andReturn());
        long second = orderIdOf(placeOrder(customerToken, item(lamp, 1))
                .andExpect(status().isCreated())
                .andReturn());

        flushAndClear();
        assertThat(second).isNotEqualTo(first);
        assertThat(countOrdersOf(customerId)).isEqualTo(2);
        assertThat(stockOf(lamp)).isEqualTo(2);
    }

    @Test
    void theKeyIsNotReturnedByThePurchaseNorByTheHistory() throws Exception {
        long lamp = physicalProduct("Desk lamp", "34.50", 4);
        String key = UUID.randomUUID().toString();
        MvcResult placed = placeOrderWithKey(customerToken, key, item(lamp, 1))
                .andExpect(status().isCreated())
                .andReturn();

        flushAndClear();
        MvcResult history = mockMvc.perform(withToken(get(HISTORY), customerToken))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(placed.getResponse().getContentAsString()).doesNotContain(key)
                .doesNotContain("idempotencyKey");
        assertThat(history.getResponse().getContentAsString()).doesNotContain(key)
                .doesNotContain("idempotencyKey");
        assertThat(history.getResponse().getContentAsString()).contains("\"id\":" + orderIdOf(placed));
    }

    @Test
    void documentsTheIdempotencyKeyHeaderAsARequiredUuidAndTheUnprocessableResponse() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/orders'].post.parameters[?(@.name == 'Idempotency-Key')].in")
                        .value(contains("header")))
                .andExpect(jsonPath("$.paths['/api/orders'].post.parameters[?(@.name == 'Idempotency-Key')].required")
                        .value(contains(true)))
                .andExpect(jsonPath(
                        "$.paths['/api/orders'].post.parameters[?(@.name == 'Idempotency-Key')].schema.format")
                        .value(contains("uuid")))
                .andExpect(jsonPath("$.paths['/api/orders'].post.responses['422'].description").value(
                        "The Idempotency-Key was already used for other products or quantities"));
    }

    /** A purchase of its own, with a key that no other request uses. */
    private ResultActions placeOrder(String token, String... items) throws Exception {
        return placeOrderWithKey(token, UUID.randomUUID().toString(), items);
    }

    private ResultActions placeOrderWithKey(String token, String key, String... items) throws Exception {
        String body = "{\"items\": [" + String.join(", ", items) + "]}";
        return mockMvc.perform(withToken(post(ORDERS).contentType(MediaType.APPLICATION_JSON).content(body)
                .header(IDEMPOTENCY_KEY, key), token));
    }

    private void assertKeyRejected(ResultActions result, String detail, long lamp) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value(detail));

        flushAndClear();
        assertThat(countOrdersOf(customerId)).isZero();
        assertThat(stockOf(lamp)).isEqualTo(4);
    }

    /** Checks that the repeated purchase was refused and that the first order and its stock are intact. */
    private void assertKeyReused(ResultActions result, long lamp) throws Exception {
        result.andExpect(status().is(422))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.detail").value(KEY_REUSED_DETAIL));

        flushAndClear();
        assertThat(countOrdersOf(customerId)).isEqualTo(1);
        assertThat(stockOf(lamp)).isEqualTo(2);
    }

    private void changeProduct(String change, long productId) throws Exception {
        if ("edited".equals(change)) {
            mockMvc.perform(withToken(MockMvcRequestBuilders.put(PRODUCTS + "/" + productId)
                            .contentType(MediaType.APPLICATION_JSON).content(REPLACEMENT_BODY), adminToken))
                    .andExpect(status().isOk());
        } else if ("deleted".equals(change)) {
            mockMvc.perform(withToken(MockMvcRequestBuilders.delete(PRODUCTS + "/" + productId), adminToken))
                    .andExpect(status().isNoContent());
        } else {
            // The first purchase already took the last unit.
            assertThat(stockOf(productId)).isZero();
        }
        flushAndClear();
    }

    private static String item(long productId, int quantity) {
        return "{\"productId\": " + productId + ", \"quantity\": " + quantity + "}";
    }

    private long physicalProduct(String name, String price, int stock) {
        PhysicalProduct product = PhysicalProduct.create(name, "Created by the order tests", Category.HOME,
                new BigDecimal(price), stock, null);
        long id = productDatabaseService.save(product).getId();
        flushAndClear();
        return id;
    }

    private long digitalProduct(String name, String price) {
        DigitalProduct product = DigitalProduct.create(name, "Created by the order tests", Category.BOOKS,
                new BigDecimal(price), DOWNLOAD_URL);
        long id = productDatabaseService.save(product).getId();
        flushAndClear();
        return id;
    }

    private List<Long> historyIds(String token, int page, int size) throws Exception {
        MvcResult result = mockMvc.perform(withToken(get(HISTORY).param("page", String.valueOf(page))
                        .param("size", String.valueOf(size)), token))
                .andExpect(status().isOk())
                .andReturn();
        List<Integer> ids = JsonPath.read(result.getResponse().getContentAsString(), "$.content[*].id");
        return ids.stream().map(Integer::longValue).collect(Collectors.toList());
    }

    /** Changes the time through JDBC, so the persistence context is cleared to read the new value. */
    private void setCreatedAt(long orderId, Instant createdAt) {
        jdbcTemplate.update("UPDATE orders SET created_at = ? WHERE id = ?", Timestamp.from(createdAt), orderId);
        flushAndClear();
    }

    private long userId(String email) {
        return jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", Long.class, email);
    }

    private Integer stockOf(long productId) {
        return jdbcTemplate.queryForObject("SELECT stock FROM products WHERE id = ?", Integer.class, productId);
    }

    private long countOrdersOf(long userId) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM orders WHERE user_id = ?", Long.class, userId);
    }

    private static long orderIdOf(MvcResult result) throws Exception {
        return orderIdOf(result.getResponse().getContentAsString());
    }

    private static long orderIdOf(String json) {
        Number id = JsonPath.read(json, "$.id");
        return id.longValue();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
