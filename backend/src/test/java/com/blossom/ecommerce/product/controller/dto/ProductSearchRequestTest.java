package com.blossom.ecommerce.product.controller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.product.domain.Category;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ProductSearchRequestTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();
    private static final String DIGITS_PRICE = "numeric value out of bounds (<10 digits>.<2 digits> expected)";
    private static final String PRICE_BELOW_ZERO = "must be greater than or equal to 0";
    private static final String PRICE_RANGE = "maxPrice: must not be less than minPrice";
    private static final String NULL_CHARACTER = "must not contain null characters";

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

    @Test
    void defaultsThePageToZeroAndTheSizeToTwentyWhenAbsent() {
        ProductSearchRequest request = request(null, null, null, null, null);

        assertThat(request.page()).isZero();
        assertThat(request.size()).isEqualTo(20);
    }

    @Test
    void keepsThePageAndSizeWhenTheyAreGiven() {
        ProductSearchRequest request = request(null, null, null, 3, 7);

        assertThat(request.page()).isEqualTo(3);
        assertThat(request.size()).isEqualTo(7);
    }

    @Test
    void stripsTheSurroundingSpacesFromTheName() {
        assertThat(request("  Desk lamp \t", null, null, null, null).name()).isEqualTo("Desk lamp");
    }

    @ParameterizedTest
    @NullSource
    @EmptySource
    @ValueSource(strings = {"   ", "\t"})
    void turnsABlankNameIntoNull(String name) {
        assertThat(request(name, null, null, null, null).name()).isNull();
    }

    @Test
    void acceptsANameOf200Characters() {
        assertThat(violations(request("a".repeat(200), null, null, null, null))).isEmpty();
    }

    @Test
    void rejectsANameOf201Characters() {
        assertThat(violations(request("a".repeat(201), null, null, null, null)))
                .containsExactly("name: size must be between 0 and 200");
    }

    @Test
    void rejectsANameWithANullCharacter() {
        assertThat(violations(request("desk\u0000lamp", null, null, null, null)))
                .containsExactly("name: " + NULL_CHARACTER);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "9999999999.99"})
    void acceptsAMinPriceWithinTheLimits(String price) {
        assertThat(violations(withMinPrice(new BigDecimal(price)))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "-0.01 | minPrice: " + PRICE_BELOW_ZERO,
        "10000000000 | minPrice: " + DIGITS_PRICE,
        "1.005 | minPrice: " + DIGITS_PRICE
    })
    void rejectsAMinPriceOutOfTheLimits(String price, String expected) {
        assertThat(violations(withMinPrice(new BigDecimal(price)))).containsExactly(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "9999999999.99"})
    void acceptsAMaxPriceWithinTheLimits(String price) {
        assertThat(violations(withMaxPrice(new BigDecimal(price)))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "-0.01 | maxPrice: " + PRICE_BELOW_ZERO,
        "10000000000 | maxPrice: " + DIGITS_PRICE,
        "1.005 | maxPrice: " + DIGITS_PRICE
    })
    void rejectsAMaxPriceOutOfTheLimits(String price, String expected) {
        assertThat(violations(withMaxPrice(new BigDecimal(price)))).containsExactly(expected);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 21474836})
    void acceptsAPageWithinTheLimits(int page) {
        assertThat(violations(request(null, null, null, page, null))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "-1 | page: must be greater than or equal to 0",
        "21474837 | page: must be less than or equal to 21474836"
    })
    void rejectsAPageOutOfTheLimits(int page, String expected) {
        assertThat(violations(request(null, null, null, page, null))).containsExactly(expected);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 100})
    void acceptsASizeWithinTheLimits(int size) {
        assertThat(violations(request(null, null, null, null, size))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "0 | size: must be greater than or equal to 1",
        "101 | size: must be less than or equal to 100"
    })
    void rejectsASizeOutOfTheLimits(int size, String expected) {
        assertThat(violations(request(null, null, null, null, size))).containsExactly(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"10.01", "10.02"})
    void reportsAMinPriceGreaterThanTheMaxPriceOnlyOnTheMaxPrice(String minPrice) {
        assertThat(violations(request(null, new BigDecimal(minPrice), new BigDecimal("10.00"), null, null)))
                .containsExactly(PRICE_RANGE);
    }

    @ParameterizedTest
    @CsvSource({"10, 10", "10, 10.00", "10.00, 10"})
    void acceptsEqualPricesWhateverTheirScale(String minPrice, String maxPrice) {
        assertThat(violations(request(null, new BigDecimal(minPrice), new BigDecimal(maxPrice), null, null)))
                .isEmpty();
    }

    @Test
    void acceptsARangeWithOnlyAMinimumPrice() {
        assertThat(violations(withMinPrice(new BigDecimal("500")))).isEmpty();
    }

    @Test
    void acceptsARangeWithOnlyAMaximumPrice() {
        assertThat(violations(withMaxPrice(new BigDecimal("5")))).isEmpty();
    }

    private static ProductSearchRequest withMinPrice(BigDecimal minPrice) {
        return request(null, minPrice, null, null, null);
    }

    private static ProductSearchRequest withMaxPrice(BigDecimal maxPrice) {
        return request(null, null, maxPrice, null, null);
    }

    private static ProductSearchRequest request(String name, BigDecimal minPrice, BigDecimal maxPrice,
            Integer page, Integer size) {
        return new ProductSearchRequest(name, Category.HOME, minPrice, maxPrice, page, size);
    }

    /** Each violation as "field: message", so that a test checks which field failed and why. */
    private static List<String> violations(ProductSearchRequest request) {
        return VALIDATOR.validate(request).stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .toList();
    }
}
