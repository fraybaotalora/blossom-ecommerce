package com.blossom.ecommerce.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.shared.exceptions.DomainException;
import java.math.BigDecimal;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class OrderItemTest {

    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";

    static Stream<Product> products() {
        return Stream.of(
                new PhysicalProduct(7L, "Desk lamp", "Dimmable lamp", Category.HOME, new BigDecimal("34.50"), true,
                        2L, 4, new BigDecimal("0.960")),
                new DigitalProduct(8L, "Guide", "E-book", Category.BOOKS, new BigDecimal("18.00"), true, 1L,
                        DOWNLOAD_URL));
    }

    @ParameterizedTest
    @MethodSource("products")
    void createCopiesTheIdNameAndPriceOfTheProduct(Product product) {
        OrderItem item = OrderItem.create(product, 2);

        assertThat(item.getId()).isNull();
        assertThat(item.getProductId()).isEqualTo(product.getId());
        assertThat(item.getProductName()).isEqualTo(product.getName());
        assertThat(item.getUnitPrice()).isEqualTo(product.getPrice());
        assertThat(item.getQuantity()).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void createRejectsAQuantityBelowOne(int quantity) {
        Product product = products().findFirst().orElseThrow();

        assertThatThrownBy(() -> OrderItem.create(product, quantity))
                .isInstanceOf(DomainException.class)
                .hasMessage("The quantity must be at least 1");
    }

    @Test
    void createAcceptsAQuantityOfOne() {
        Product product = products().findFirst().orElseThrow();

        assertThat(OrderItem.create(product, 1).getQuantity()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({
        "34.50, 3, 103.50",
        "0.01, 1000, 10.00",
        "199.00, 1, 199.00"
    })
    void subtotalIsThePriceTimesTheQuantity(String price, int quantity, String expected) {
        OrderItem item = new OrderItem(null, 1L, "Item", new BigDecimal(price), quantity);

        assertThat(item.subtotal()).isEqualTo(new BigDecimal(expected));
    }
}
