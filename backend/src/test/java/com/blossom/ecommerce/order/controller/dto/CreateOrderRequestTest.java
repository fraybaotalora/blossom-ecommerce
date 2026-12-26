package com.blossom.ecommerce.order.controller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CreateOrderRequestTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();
    private static final String DISTINCT_MESSAGE =
            "must not repeat a product; send each product once with its total quantity";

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

    private static OrderItemRequest item(Long productId, Integer quantity) {
        return new OrderItemRequest(productId, quantity);
    }

    private static List<OrderItemRequest> distinctItems(int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(id -> item((long) id, 1))
                .toList();
    }

    private static List<String> violations(List<OrderItemRequest> items) {
        return VALIDATOR.validate(new CreateOrderRequest(items)).stream()
                .map(CreateOrderRequestTest::describe)
                .sorted()
                .toList();
    }

    private static String describe(ConstraintViolation<CreateOrderRequest> violation) {
        return violation.getPropertyPath() + ": " + violation.getMessage();
    }

    @Test
    void rejectsAMissingItemList() {
        assertThat(violations(null)).containsExactly("items: must not be null");
    }

    @Test
    void rejectsAnEmptyItemList() {
        assertThat(violations(List.of())).containsExactly("items: size must be between 1 and 50");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 50})
    void acceptsBetweenOneAndFiftyItems(int count) {
        assertThat(violations(distinctItems(count))).isEmpty();
    }

    @Test
    void rejectsMoreThanFiftyItems() {
        assertThat(violations(distinctItems(51))).containsExactly("items: size must be between 1 and 50");
    }

    @Test
    void rejectsANullElementInTheList() {
        List<OrderItemRequest> items = Arrays.asList((OrderItemRequest) null);

        assertThat(violations(items)).containsExactly("items[0].<list element>: must not be null");
    }

    @Test
    void rejectsAnItemWithoutProductId() {
        assertThat(violations(List.of(item(null, 1)))).containsExactly("items[0].productId: must not be null");
    }

    @Test
    void rejectsAnItemWithoutQuantity() {
        assertThat(violations(List.of(item(1L, null)))).containsExactly("items[0].quantity: must not be null");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 1000})
    void acceptsAQuantityFromOneToOneThousand(int quantity) {
        assertThat(violations(List.of(item(1L, quantity)))).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "0, items[0].quantity: must be greater than or equal to 1",
        "1001, items[0].quantity: must be less than or equal to 1000"
    })
    void rejectsAQuantityOutsideOneToOneThousand(int quantity, String expected) {
        assertThat(violations(List.of(item(1L, quantity)))).containsExactly(expected);
    }

    @Test
    void reportsTheIndexOfTheItemWithTheInvalidQuantity() {
        List<OrderItemRequest> items = List.of(item(1L, 2), item(2L, 0));

        assertThat(violations(items)).containsExactly("items[1].quantity: must be greater than or equal to 1");
    }

    @Test
    void rejectsARepeatedProductWithTheExactMessageOnItems() {
        List<OrderItemRequest> items = List.of(item(1L, 1), item(2L, 1), item(1L, 3));

        assertThat(violations(items)).containsExactly("items: " + DISTINCT_MESSAGE);
    }

}
