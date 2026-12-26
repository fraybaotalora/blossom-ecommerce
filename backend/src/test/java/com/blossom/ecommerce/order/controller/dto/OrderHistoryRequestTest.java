package com.blossom.ecommerce.order.controller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.shared.web.PageQuery;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class OrderHistoryRequestTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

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

    private static List<String> violations(Integer page, Integer size) {
        return VALIDATOR.validate(new OrderHistoryRequest(page, size)).stream()
                .map(OrderHistoryRequestTest::describe)
                .sorted()
                .toList();
    }

    private static String describe(ConstraintViolation<OrderHistoryRequest> violation) {
        return violation.getPropertyPath() + ": " + violation.getMessage();
    }

    @Test
    void defaultsThePageToZeroAndTheSizeToTwentyWhenAbsent() {
        OrderHistoryRequest request = new OrderHistoryRequest(null, null);

        assertThat(request.page()).isZero();
        assertThat(request.size()).isEqualTo(20);
    }

    @Test
    void keepsThePageAndSizeWhenTheyAreGiven() {
        OrderHistoryRequest request = new OrderHistoryRequest(3, 7);

        assertThat(request.page()).isEqualTo(3);
        assertThat(request.size()).isEqualTo(7);
    }

    @Test
    void acceptsAbsentPageAndSize() {
        assertThat(violations(null, null)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, PageQuery.MAX_PAGE})
    void acceptsAPageFromZeroToTheLargestPageAllowed(int page) {
        assertThat(violations(page, 20)).isEmpty();
    }

    @Test
    void rejectsANegativePage() {
        assertThat(violations(-1, 20)).containsExactly("page: must be greater than or equal to 0");
    }

    @Test
    void rejectsAPageBeyondTheLargestPageAllowed() {
        assertThat(violations(PageQuery.MAX_PAGE + 1, 20))
                .containsExactly("page: must be less than or equal to " + PageQuery.MAX_PAGE);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, PageQuery.MAX_SIZE})
    void acceptsASizeFromOneToOneHundred(int size) {
        assertThat(violations(0, size)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "0, size: must be greater than or equal to 1",
        "101, size: must be less than or equal to 100"
    })
    void rejectsASizeOutsideOneToOneHundred(int size, String expected) {
        assertThat(violations(0, size)).containsExactly(expected);
    }
}
