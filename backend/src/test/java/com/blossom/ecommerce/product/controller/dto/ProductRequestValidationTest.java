package com.blossom.ecommerce.product.controller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.ProductType;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ProductRequestValidationTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();
    private static final String DIGITS_PRICE = "numeric value out of bounds (<10 digits>.<2 digits> expected)";
    private static final String DIGITS_WEIGHT = "numeric value out of bounds (<7 digits>.<3 digits> expected)";
    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";
    private static final String NAME = "Desk lamp";
    private static final String DESCRIPTION = "Dimmable lamp";
    private static final BigDecimal PRICE = new BigDecimal("34.50");
    private static final BigDecimal WEIGHT = new BigDecimal("0.960");

    private static Locale defaultLocale;

    // Messages are interpolated in the default locale, so they are fixed to English for the assertions.
    @BeforeAll
    static void useEnglishMessages() {
        defaultLocale = Locale.getDefault();
        Locale.setDefault(Locale.ENGLISH);
    }

    @AfterAll
    static void restoreLocaleAndCloseFactory() {
        Locale.setDefault(defaultLocale);
        FACTORY.close();
    }

    static Stream<ProductRequest> validRequests() {
        return Stream.of(validPhysical(), validDigital());
    }

    @ParameterizedTest
    @MethodSource("validRequests")
    void acceptsAValidRequestOfEachType(ProductRequest request) {
        assertThat(violations(request)).isEmpty();
    }

    @Test
    void acceptsAPhysicalProductWithoutWeight() {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME, PRICE, 4, null, null)))
                .isEmpty();
    }

    @ParameterizedTest
    @NullSource
    @EmptySource
    @ValueSource(strings = {"   ", "\t"})
    void rejectsABlankName(String name) {
        assertThat(violations(request(ProductType.PHYSICAL, name, DESCRIPTION, Category.HOME, PRICE, 4, WEIGHT, null)))
                .containsExactly("name: must not be blank");
    }

    @Test
    void acceptsANameOf200Characters() {
        assertThat(violations(request(ProductType.PHYSICAL, "a".repeat(200), DESCRIPTION, Category.HOME, PRICE, 4,
                WEIGHT, null))).isEmpty();
    }

    @Test
    void rejectsANameOf201Characters() {
        assertThat(violations(request(ProductType.PHYSICAL, "a".repeat(201), DESCRIPTION, Category.HOME, PRICE, 4,
                WEIGHT, null))).containsExactly("name: size must be between 0 and 200");
    }

    @Test
    void acceptsADescriptionOf2000Characters() {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, "a".repeat(2000), Category.HOME, PRICE, 4,
                WEIGHT, null))).isEmpty();
    }

    @Test
    void rejectsADescriptionOf2001Characters() {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, "a".repeat(2001), Category.HOME, PRICE, 4,
                WEIGHT, null))).containsExactly("description: size must be between 0 and 2000");
    }

    @ParameterizedTest
    @NullSource
    @EmptySource
    @ValueSource(strings = {"   "})
    void rejectsABlankDescription(String description) {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, description, Category.HOME, PRICE, 4, WEIGHT,
                null))).containsExactly("description: must not be blank");
    }

    @Test
    void reportsAMissingTypeAndAddsNoTypeRule() {
        // Stock is missing and a download URL is present, which would break both type rules if they ran.
        ProductRequest request = request(null, NAME, DESCRIPTION, Category.HOME, PRICE, null, WEIGHT, DOWNLOAD_URL);

        assertThat(violations(request)).containsExactly("type: must not be null");
    }

    @Test
    void reportsAMissingCategory() {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, null, PRICE, 4, WEIGHT, null)))
                .containsExactly("category: must not be null");
    }

    @ParameterizedTest
    @CsvSource({"0", "0.10", "12.30", "9999999999.99"})
    void acceptsPricesWithinTheLimits(String price) {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME,
                new BigDecimal(price), 4, WEIGHT, null))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "-0.01 | price: must be greater than or equal to 0",
        "10000000000 | price: " + DIGITS_PRICE,
        "1.005 | price: " + DIGITS_PRICE,
        "12.300 | price: " + DIGITS_PRICE
    })
    void rejectsPricesOutOfTheLimits(String price, String expected) {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME,
                new BigDecimal(price), 4, WEIGHT, null))).containsExactly(expected);
    }

    @Test
    void rejectsAMissingPrice() {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME, null, 4, WEIGHT,
                null))).containsExactly("price: must not be null");
    }

    @Test
    void acceptsZeroStock() {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME, PRICE, 0, WEIGHT,
                null))).isEmpty();
    }

    @Test
    void rejectsNegativeStock() {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME, PRICE, -1, WEIGHT,
                null))).containsExactly("stock: must be greater than or equal to 0");
    }

    @ParameterizedTest
    @CsvSource({"0", "9999999.999"})
    void acceptsWeightsWithinTheLimits(String weight) {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME, PRICE, 4,
                new BigDecimal(weight), null))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "-0.001 | weight: must be greater than or equal to 0",
        "10000000 | weight: " + DIGITS_WEIGHT,
        "1.0005 | weight: " + DIGITS_WEIGHT
    })
    void rejectsWeightsOutOfTheLimits(String weight, String expected) {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME, PRICE, 4,
                new BigDecimal(weight), null))).containsExactly(expected);
    }

    @Test
    void requiresStockForAPhysicalProduct() {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME, PRICE, null, WEIGHT,
                null))).containsExactly("stock: is required for a physical product");
    }

    @ParameterizedTest
    @ValueSource(strings = {DOWNLOAD_URL, ""})
    void rejectsADownloadUrlForAPhysicalProduct(String downloadUrl) {
        assertThat(violations(request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME, PRICE, 4, WEIGHT,
                downloadUrl))).containsExactly("downloadUrl: is not allowed for a physical product");
    }

    @Test
    void requiresADownloadUrlForADigitalProduct() {
        assertThat(violations(request(ProductType.DIGITAL, NAME, DESCRIPTION, Category.SOFTWARE, PRICE, null, null,
                null))).containsExactly("downloadUrl: is required for a digital product");
    }

    @Test
    void rejectsStockForADigitalProduct() {
        assertThat(violations(request(ProductType.DIGITAL, NAME, DESCRIPTION, Category.SOFTWARE, PRICE, 3, null,
                DOWNLOAD_URL))).containsExactly("stock: is not allowed for a digital product");
    }

    @Test
    void rejectsWeightForADigitalProduct() {
        assertThat(violations(request(ProductType.DIGITAL, NAME, DESCRIPTION, Category.SOFTWARE, PRICE, null, WEIGHT,
                DOWNLOAD_URL))).containsExactly("weight: is not allowed for a digital product");
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://downloads.example.com/guide.epub", DOWNLOAD_URL,
        "HTTP://downloads.example.com/guide.epub"})
    void acceptsHttpAndHttpsDownloadUrls(String downloadUrl) {
        assertThat(violations(digitalWithUrl(downloadUrl))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "ftp://downloads.example.com/guide.epub",
        "/downloads/guide.epub",
        "downloads.example.com/guide.epub",
        "https://",
        "https:///guide.epub",
        "https://downloads.example.com/my guide.epub",
        "mailto:someone@example.com"
    })
    void rejectsDownloadUrlsThatAreNotWebAddresses(String downloadUrl) {
        assertThat(violations(digitalWithUrl(downloadUrl)))
                .containsExactly("downloadUrl: must be an http or https URL");
    }

    @Test
    void rejectsAnEmptyDownloadUrlForADigitalProduct() {
        assertThat(violations(digitalWithUrl("")))
                .containsExactly("downloadUrl: must be an http or https URL");
    }

    @Test
    void acceptsADownloadUrlOf2048Characters() {
        assertThat(violations(digitalWithUrl(urlOfLength(2048)))).isEmpty();
    }

    @Test
    void rejectsADownloadUrlOf2049Characters() {
        assertThat(violations(digitalWithUrl(urlOfLength(2049))))
                .containsExactly("downloadUrl: size must be between 0 and 2048");
    }

    @Test
    void reportsSeveralMistakesTogether() {
        ProductRequest request = request(ProductType.PHYSICAL, "", DESCRIPTION, Category.HOME, new BigDecimal("-1"),
                null, WEIGHT, DOWNLOAD_URL);

        assertThat(violations(request)).containsExactlyInAnyOrder(
                "name: must not be blank",
                "price: must be greater than or equal to 0",
                "stock: is required for a physical product",
                "downloadUrl: is not allowed for a physical product");
    }

    private static ProductRequest validPhysical() {
        return request(ProductType.PHYSICAL, NAME, DESCRIPTION, Category.HOME, PRICE, 4, WEIGHT, null);
    }

    private static ProductRequest validDigital() {
        return request(ProductType.DIGITAL, NAME, DESCRIPTION, Category.BOOKS, PRICE, null, null, DOWNLOAD_URL);
    }

    private static ProductRequest digitalWithUrl(String downloadUrl) {
        return request(ProductType.DIGITAL, NAME, DESCRIPTION, Category.BOOKS, PRICE, null, null, downloadUrl);
    }

    private static ProductRequest request(ProductType type, String name, String description, Category category,
            BigDecimal price, Integer stock, BigDecimal weight, String downloadUrl) {
        return new ProductRequest(type, name, description, category, price, stock, weight, downloadUrl);
    }

    private static String urlOfLength(int length) {
        String prefix = "https://example.com/";
        return prefix + "a".repeat(length - prefix.length());
    }

    /** Each violation as "field: message", so that a test checks which field failed and why. */
    private static List<String> violations(ProductRequest request) {
        return VALIDATOR.validate(request).stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .toList();
    }
}
