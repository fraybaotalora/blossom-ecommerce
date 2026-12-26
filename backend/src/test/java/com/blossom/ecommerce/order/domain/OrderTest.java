package com.blossom.ecommerce.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.shared.exceptions.DomainException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class OrderTest {

    private static final Long USER_ID = 9L;
    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";
    private static final UUID KEY = UUID.fromString("3f2b8c1e-5d4a-4e6f-9a7b-1c2d3e4f5a6b");

    static Stream<Arguments> purchasesThatAreTheSame() {
        return Stream.of(
                Arguments.of(List.of(lamp(2), guide(1)), Map.of(1L, 2, 2L, 1)),
                Arguments.of(List.of(guide(1), lamp(2)), Map.of(1L, 2, 2L, 1)),
                Arguments.of(List.of(lamp(2)), Map.of(1L, 2)));
    }

    static Stream<Arguments> purchasesThatAreDifferent() {
        return Stream.of(
                Arguments.of(Map.of(1L, 3, 2L, 1)),
                Arguments.of(Map.of(1L, 2)),
                Arguments.of(Map.of(1L, 2, 2L, 1, 3L, 1)),
                Arguments.of(Map.of(1L, 2, 3L, 1)),
                Arguments.of(Map.of(2L, 2, 1L, 1)));
    }

    private static OrderItem lamp(int quantity) {
        return OrderItem.create(new PhysicalProduct(1L, "Desk lamp", "Dimmable lamp", Category.HOME,
                new BigDecimal("34.50"), true, 2L, 10, null), quantity);
    }

    private static OrderItem guide(int quantity) {
        return OrderItem.create(new DigitalProduct(2L, "Guide", "E-book", Category.BOOKS,
                new BigDecimal("18.00"), true, 1L, DOWNLOAD_URL), quantity);
    }

    @Test
    void createKeepsTheUserAndTheItemsInTheGivenOrder() {
        Order order = Order.create(USER_ID, List.of(guide(1), lamp(2)), KEY);

        assertThat(order.getUserId()).isEqualTo(USER_ID);
        assertThat(order.getItems()).extracting(OrderItem::getProductId).containsExactly(2L, 1L);
    }

    @Test
    void createdOrderHasNoIdYet() {
        Order order = Order.create(USER_ID, List.of(lamp(1)), KEY);

        assertThat(order.getId()).isNull();
    }

    @Test
    void createSetsTheCreationTimeBetweenTheCallsBeforeAndAfter() {
        Instant before = Instant.now().truncatedTo(ChronoUnit.MICROS);

        Order order = Order.create(USER_ID, List.of(lamp(1)), KEY);

        Instant after = Instant.now();
        assertThat(order.getCreatedAt()).isBetween(before, after);
    }

    @Test
    void createdAtHasNoNanosecondsBeyondMicroseconds() {
        Order order = Order.create(USER_ID, List.of(lamp(1)), KEY);

        assertThat(order.getCreatedAt().getNano() % 1_000).isZero();
    }

    @Test
    void createRejectsAnOrderWithoutItems() {
        assertThatThrownBy(() -> Order.create(USER_ID, List.of(), KEY))
                .isInstanceOf(DomainException.class)
                .hasMessage("An order needs at least one item");
    }

    @Test
    void createRejectsAProductListedTwice() {
        assertThatThrownBy(() -> Order.create(USER_ID, List.of(lamp(1), lamp(2)), KEY))
                .isInstanceOf(DomainException.class)
                .hasMessage("An order cannot list a product twice");
    }

    @Test
    void totalSumsTheSubtotalsOfSeveralItemsExactly() {
        // 34.50 x 2 + 18.00 x 3 + 0.01 x 1, added without rounding errors.
        Order order = Order.create(USER_ID, List.of(lamp(2), guide(3),
                OrderItem.create(new DigitalProduct(3L, "Sticker", "Vinyl", Category.HOME,
                        new BigDecimal("0.01"), true, 1L, DOWNLOAD_URL), 1)), KEY);

        assertThat(order.total()).isEqualTo(new BigDecimal("123.01"));
    }

    @Test
    void totalOfAnOrderWithOneItemIsTheSubtotalOfThatItem() {
        Order order = Order.create(USER_ID, List.of(lamp(4)), KEY);

        assertThat(order.total()).isEqualTo(new BigDecimal("138.00"));
    }

    @Test
    void itemsCannotBeChangedThroughTheOrder() {
        Order order = Order.create(USER_ID, List.of(lamp(1)), KEY);

        assertThatThrownBy(() -> order.getItems().add(guide(1)))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(order.getItems()).hasSize(1);
    }

    @Test
    void itemsDoNotChangeWhenTheListGivenToCreateIsChanged() {
        List<OrderItem> original = new ArrayList<>(List.of(lamp(1)));
        Order order = Order.create(USER_ID, original, KEY);

        original.add(guide(1));

        assertThat(order.getItems()).hasSize(1);
        assertThat(order.total()).isEqualTo(new BigDecimal("34.50"));
    }

    @Test
    void createKeepsTheIdempotencyKey() {
        Order order = Order.create(USER_ID, List.of(lamp(1)), KEY);

        assertThat(order.getIdempotencyKey()).isEqualTo(KEY);
    }

    @ParameterizedTest
    @MethodSource("purchasesThatAreTheSame")
    void isSamePurchaseIsTrueForTheSameQuantitiesOfTheSameProductsInAnyOrder(List<OrderItem> items,
            Map<Long, Integer> requested) {
        Order order = Order.create(USER_ID, items, KEY);

        assertThat(order.isSamePurchase(requested)).isTrue();
    }

    @Test
    void isSamePurchaseIgnoresTheNameAndThePriceOfTheProducts() {
        OrderItem renamed = OrderItem.create(new PhysicalProduct(1L, "Other name", "Other", Category.BOOKS,
                new BigDecimal("1.00"), true, 7L, 3, null), 2);
        Order order = Order.create(USER_ID, List.of(renamed), KEY);

        assertThat(order.isSamePurchase(Map.of(1L, 2))).isTrue();
    }

    @ParameterizedTest
    @MethodSource("purchasesThatAreDifferent")
    void isSamePurchaseIsFalseForAnotherQuantityOrAnotherSetOfProducts(Map<Long, Integer> requested) {
        Order order = Order.create(USER_ID, List.of(lamp(2), guide(1)), KEY);

        assertThat(order.isSamePurchase(requested)).isFalse();
    }
}
