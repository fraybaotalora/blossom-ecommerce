package com.blossom.ecommerce.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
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

/**
 * Every test is rolled back, so the shared database keeps only the seed data. The seed products never
 * contain the word of the tests, so each search only sees the products that the test created.
 */
@Transactional
class ProductSearchIT extends AbstractIntegrationTest {

    private static final String PRODUCTS = "/api/products";
    // Distinctive word of the products created by the tests; the seed data does not contain it.
    private static final String WORD = "quorvani";
    private static final String DESCRIPTION = "Created by the search tests";
    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";
    private static final int DEFAULT_SIZE = 20;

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
    void returnsTheFirstPageOfTwentyWhenNoFilterIsGiven() throws Exception {
        long active = activeProductCount();

        search()
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(DEFAULT_SIZE))
                .andExpect(jsonPath("$.totalElements").value(active))
                .andExpect(jsonPath("$.totalPages").value((active + DEFAULT_SIZE - 1) / DEFAULT_SIZE))
                .andExpect(jsonPath("$.content.length()").value(Math.min(DEFAULT_SIZE, active)));
    }

    @Test
    void findsProductsWhoseNameContainsTheText() throws Exception {
        physical("Desk " + WORD + " lamp", Category.HOME, "20.00");
        physical(capitalized(WORD) + " kettle", Category.HOME, "30.00");
        physical("Unrelated chair", Category.HOME, "40.00");

        search("name", WORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].name", contains("Desk quorvani lamp", "Quorvani kettle")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"quorvani", "QUORVANI", "QuOrVaNi"})
    void matchesTheNameIgnoringCase(String text) throws Exception {
        physical("Quorvani kettle", Category.HOME, "30.00");

        search("name", text)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Quorvani kettle")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"crème", "brûlée"})
    void matchesAccentedCharacters(String text) throws Exception {
        physical("Crème Brûlée " + capitalized(WORD), Category.HOME, "12.00");
        physical("Plain " + capitalized(WORD), Category.HOME, "14.00");

        search("name", text)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[*].name", contains("Crème Brûlée Quorvani")));
    }

    @Test
    void ignoresTheSurroundingSpacesOfTheName() throws Exception {
        physical("Quorvani kettle", Category.HOME, "30.00");

        search("name", "   " + WORD + "  ")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Quorvani kettle")));
    }

    @Test
    void treatsThePercentSignAsALiteralCharacter() throws Exception {
        physical("Discount 50% " + capitalized(WORD), Category.HOME, "10.00");
        // Would match "50% quorvani" if the percent sign were a wildcard.
        physical("Discount 500 " + capitalized(WORD), Category.HOME, "10.00");

        search("name", "50% " + WORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Discount 50% Quorvani")));
    }

    @Test
    void treatsTheUnderscoreAsALiteralCharacter() throws Exception {
        physical("Model a_b " + capitalized(WORD), Category.HOME, "10.00");
        // Would match "a_b quorvani" if the underscore were a wildcard for one character.
        physical("Model axb " + capitalized(WORD), Category.HOME, "10.00");

        search("name", "a_b " + WORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Model a_b Quorvani")));
    }

    @Test
    void treatsTheBackslashAsALiteralCharacter() throws Exception {
        physical("Folder a\\b " + capitalized(WORD), Category.HOME, "10.00");
        // Would match "a\b quorvani" if the backslash were read as an escape character.
        physical("Folder ab " + capitalized(WORD), Category.HOME, "10.00");

        search("name", "a\\b " + WORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Folder a\\b Quorvani")));
    }

    @Test
    void filtersByCategory() throws Exception {
        physical("Quorvani novel", Category.BOOKS, "12.00");
        physical("Quorvani lamp", Category.HOME, "12.00");

        search("name", WORD, "category", "BOOKS")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", contains("Quorvani novel")));
    }

    @Test
    void includesProductsExactlyAtBothPriceLimitsAndExcludesThoseOneCentOutside() throws Exception {
        physical("Quorvani below", Category.HOME, "9.99");
        physical("Quorvani low", Category.HOME, "10.00");
        physical("Quorvani high", Category.HOME, "20.00");
        physical("Quorvani above", Category.HOME, "20.01");

        search("name", WORD, "minPrice", "10.00", "maxPrice", "20.00")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].name", contains("Quorvani high", "Quorvani low")));
    }

    @Test
    void combinesEveryFilterAndReturnsOnlyTheProductThatMeetsAll() throws Exception {
        physical("Quorvani target", Category.HOME, "50.00");
        // Each decoy fails exactly one of the filters.
        physical("Quorvani below", Category.HOME, "39.99");
        physical("Quorvani above", Category.HOME, "60.01");
        physical("Quorvani elsewhere", Category.ELECTRONICS, "50.00");
        physical("Unrelated target", Category.HOME, "50.00");

        search("name", WORD, "category", "HOME", "minPrice", "40.00", "maxPrice", "60.00")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[*].name", contains("Quorvani target")));
    }

    @Test
    void neverReturnsInactiveProductsNorCountsThemInTheTotal() throws Exception {
        physical("Quorvani live", Category.HOME, "10.00");
        deactivate(physical("Quorvani retired", Category.HOME, "10.00"));

        search("name", WORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content[*].name", contains("Quorvani live")));
    }

    @Test
    void ordersByNameAndThenByIdForEqualNames() throws Exception {
        long delta = physical("Quorvani delta", Category.HOME, "10.00");
        long alpha = physical("Quorvani alpha", Category.HOME, "10.00");
        long firstTwin = physical("Quorvani twin", Category.HOME, "10.00");
        long secondTwin = physical("Quorvani twin", Category.HOME, "10.00");
        long bravo = physical("Quorvani bravo", Category.HOME, "10.00");

        MvcResult result = search("name", WORD)
                .andExpect(status().isOk())
                .andReturn();

        assertThat(contentIds(result)).containsExactly(alpha, bravo, delta, firstTwin, secondTwin);
    }

    @Test
    void walksEveryPageOnceInOrderWithTheRightTotals() throws Exception {
        long delta = physical("Quorvani delta", Category.HOME, "10.00");
        long alpha = physical("Quorvani alpha", Category.HOME, "10.00");
        long firstTwin = physical("Quorvani twin", Category.HOME, "10.00");
        long secondTwin = physical("Quorvani twin", Category.HOME, "10.00");
        long bravo = physical("Quorvani bravo", Category.HOME, "10.00");
        List<Long> expected = List.of(alpha, bravo, delta, firstTwin, secondTwin);
        List<Long> walked = new ArrayList<>();

        for (int page = 0; page < 3; page++) {
            MvcResult result = search("name", WORD, "size", "2", "page", String.valueOf(page))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(page))
                    .andExpect(jsonPath("$.size").value(2))
                    .andExpect(jsonPath("$.totalElements").value(5))
                    .andExpect(jsonPath("$.totalPages").value(3))
                    .andExpect(jsonPath("$.content.length()").value(page < 2 ? 2 : 1))
                    .andReturn();
            walked.addAll(contentIds(result));
        }

        assertThat(walked).containsExactlyElementsOf(expected);
    }

    @Test
    void returnsAnEmptyPageWhenNothingMatches() throws Exception {
        physical("Quorvani kettle", Category.HOME, "30.00");

        search("name", "no-such-product-xyz")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void returnsAnEmptyPageBeyondTheLastPageWithTheRightTotals() throws Exception {
        physical("Quorvani alpha", Category.HOME, "10.00");
        physical("Quorvani bravo", Category.HOME, "10.00");
        physical("Quorvani charlie", Category.HOME, "10.00");

        search("name", WORD, "page", "50", "size", "2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(50))
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void answersTheLargestAllowedPageWithTheLargestSize() throws Exception {
        physical("Quorvani alpha", Category.HOME, "10.00");

        // The offset of this page is 2147483600, the largest one that fits in an int.
        search("name", WORD, "page", "21474836", "size", "100")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(21474836))
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"name", "category", "minPrice", "maxPrice", "page", "size"})
    void treatsAnEmptyParameterAsAbsent(String parameter) throws Exception {
        long active = activeProductCount();

        search(parameter, "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(DEFAULT_SIZE))
                .andExpect(jsonPath("$.totalElements").value(active));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "category | FOOD | category | Invalid value",
        "minPrice | abc | minPrice | Invalid value",
        "maxPrice | abc | maxPrice | Invalid value",
        "page | abc | page | Invalid value",
        "size | abc | size | Invalid value",
        "minPrice | -1 | minPrice | must be greater than or equal to 0",
        "maxPrice | -0.01 | maxPrice | must be greater than or equal to 0",
        "size | 0 | size | must be greater than or equal to 1",
        "size | 101 | size | must be less than or equal to 100",
        "page | -1 | page | must be greater than or equal to 0",
        "page | 2147483647 | page | must be less than or equal to 21474836"
    })
    void rejectsAnInvalidParameterNamingTheField(String parameter, String value, String field, String message)
            throws Exception {
        search(parameter, value)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", contains(field)))
                .andExpect(jsonPath("$.errors[*].message", contains(message)));
    }

    @Test
    void rejectsAMinPriceAboveTheMaxPriceOnTheMaxPrice() throws Exception {
        search("minPrice", "50.00", "maxPrice", "10.00")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", contains("maxPrice")))
                .andExpect(jsonPath("$.errors[*].message", contains("must not be less than minPrice")));
    }

    @Test
    void rejectsAnInvalidTokenEvenOnThePublicSearch() throws Exception {
        searchWithToken("not-a-token")
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @ParameterizedTest
    @ValueSource(strings = {"anonymous", "customer", "administrator"})
    void leavesOutTheDownloadUrlOfADigitalProductForEveryRole(String role) throws Exception {
        digital("Quorvani guide", Category.BOOKS, "18.00");
        String token = switch (role) {
            case "customer" -> customerToken;
            case "administrator" -> adminToken;
            default -> null;
        };

        searchWithToken(token, "name", WORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("DIGITAL"))
                .andExpect(jsonPath("$.content[0].downloadUrl").doesNotExist());
    }

    @Test
    void returnsTheOtherFieldsOfAPhysicalAndADigitalProduct() throws Exception {
        digital("Quorvani guide", Category.BOOKS, "18.00");
        save(PhysicalProduct.create("Quorvani lamp", "Dimmable lamp", Category.HOME, new BigDecimal("34.50"),
                4, new BigDecimal("0.960")));

        search("name", WORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("DIGITAL"))
                .andExpect(jsonPath("$.content[0].name").value("Quorvani guide"))
                .andExpect(jsonPath("$.content[0].description").value(DESCRIPTION))
                .andExpect(jsonPath("$.content[0].category").value("BOOKS"))
                .andExpect(jsonPath("$.content[0].price").value(18.0))
                .andExpect(jsonPath("$.content[0].stock").doesNotExist())
                .andExpect(jsonPath("$.content[0].weight").doesNotExist())
                .andExpect(jsonPath("$.content[1].type").value("PHYSICAL"))
                .andExpect(jsonPath("$.content[1].name").value("Quorvani lamp"))
                .andExpect(jsonPath("$.content[1].description").value("Dimmable lamp"))
                .andExpect(jsonPath("$.content[1].category").value("HOME"))
                .andExpect(jsonPath("$.content[1].price").value(34.5))
                .andExpect(jsonPath("$.content[1].stock").value(4))
                .andExpect(jsonPath("$.content[1].weight").value(0.96))
                .andExpect(jsonPath("$.content[1].downloadUrl").doesNotExist());
    }

    @Test
    void documentsTheSearchAsPublicWithItsSixParameters() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                // Searching is public, so the operation overrides the global requirement of a token.
                .andExpect(jsonPath("$.paths['/api/products'].get.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/products'].get.parameters[*].name",
                        containsInAnyOrder("name", "category", "minPrice", "maxPrice", "page", "size")));
    }

    private ResultActions search(String... nameValuePairs) throws Exception {
        return searchWithToken(null, nameValuePairs);
    }

    /** Sends the search with the given token, or anonymously when it is null. */
    private ResultActions searchWithToken(String token, String... nameValuePairs) throws Exception {
        // Pending changes reach the database first, so the search sees the products of the test.
        entityManager.flush();
        MockHttpServletRequestBuilder request = MockMvcRequestBuilders.get(PRODUCTS);
        for (int i = 0; i < nameValuePairs.length; i += 2) {
            request.param(nameValuePairs[i], nameValuePairs[i + 1]);
        }
        return mockMvc.perform(withToken(request, token));
    }

    private long physical(String name, Category category, String price) {
        return save(PhysicalProduct.create(name, DESCRIPTION, category, new BigDecimal(price), 5, null));
    }

    private long digital(String name, Category category, String price) {
        return save(DigitalProduct.create(name, DESCRIPTION, category, new BigDecimal(price), DOWNLOAD_URL));
    }

    private long save(Product product) {
        return productDatabaseService.save(product).getId();
    }

    private void deactivate(long id) {
        Product product = productDatabaseService.findActiveById(id).orElseThrow();
        product.deactivate();
        productDatabaseService.save(product);
    }

    private long activeProductCount() {
        entityManager.flush();
        return jdbcTemplate.queryForObject("SELECT count(*) FROM products WHERE active", Long.class);
    }

    /** The ids of the products on the page, in the order they were returned. */
    private static List<Long> contentIds(MvcResult result) throws Exception {
        List<Number> ids = JsonPath.read(result.getResponse().getContentAsString(), "$.content[*].id");
        return ids.stream().map(Number::longValue).toList();
    }

    private static String capitalized(String word) {
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }
}
