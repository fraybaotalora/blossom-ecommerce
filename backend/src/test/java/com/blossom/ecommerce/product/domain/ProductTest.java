package com.blossom.ecommerce.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blossom.ecommerce.product.exceptions.InsufficientStockException;
import com.blossom.ecommerce.product.exceptions.ProductTypeChangeException;
import java.math.BigDecimal;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class ProductTest {

    private static final String DOWNLOAD_URL = "https://downloads.example.com/editor.zip";

    static Stream<Product> newProducts() {
        return Stream.of(
                PhysicalProduct.create("  Lamp  ", "  Dimmable  ", Category.HOME, new BigDecimal("34.5"), 3,
                        new BigDecimal("0.96")),
                DigitalProduct.create("  Editor  ", "  Desktop  ", Category.SOFTWARE, new BigDecimal("59"),
                        DOWNLOAD_URL));
    }

    static Stream<Arguments> productsWithAnotherType() {
        return Stream.of(
                Arguments.of(PhysicalProduct.create("Lamp", "Lamp", Category.HOME, BigDecimal.ONE, 1, null),
                        ProductType.DIGITAL),
                Arguments.of(DigitalProduct.create("Editor", "Editor", Category.SOFTWARE, BigDecimal.ONE,
                        DOWNLOAD_URL), ProductType.PHYSICAL));
    }

    @ParameterizedTest
    @MethodSource("newProducts")
    void aNewProductHasNoIdOrVersionAndIsActive(Product product) {
        assertThat(product.getId()).isNull();
        assertThat(product.getVersion()).isNull();
        assertThat(product.isActive()).isTrue();
    }

    @Test
    void createStripsTheSpacesAroundTheNameAndDescriptionOfAPhysicalProduct() {
        PhysicalProduct product = PhysicalProduct.create("  Lamp  ", "\tDimmable\n", Category.HOME, BigDecimal.ONE, 1,
                null);

        assertThat(product.getName()).isEqualTo("Lamp");
        assertThat(product.getDescription()).isEqualTo("Dimmable");
    }

    @Test
    void createStripsTheSpacesAroundTheNameAndDescriptionOfADigitalProduct() {
        DigitalProduct product = DigitalProduct.create("  Editor  ", "\tDesktop\n", Category.SOFTWARE, BigDecimal.ONE,
                DOWNLOAD_URL);

        assertThat(product.getName()).isEqualTo("Editor");
        assertThat(product.getDescription()).isEqualTo("Desktop");
    }

    @ParameterizedTest
    @CsvSource({"34.5,34.50", "59,59.00", "0,0.00", "1.005,1.01", "9999999999.99,9999999999.99"})
    void createKeepsExactlyTwoDecimalsOfThePriceRoundingHalfUp(String price, String expected) {
        DigitalProduct product = DigitalProduct.create("Editor", "Desktop", Category.SOFTWARE,
                new BigDecimal(price), DOWNLOAD_URL);

        assertThat(product.getPrice()).isEqualTo(new BigDecimal(expected));
    }

    @ParameterizedTest
    @CsvSource({"0.8,0.800", "1.0005,1.001", "9999999.999,9999999.999"})
    void createKeepsExactlyThreeDecimalsOfTheWeightRoundingHalfUp(String weight, String expected) {
        PhysicalProduct product = PhysicalProduct.create("Mug", "Ceramic", Category.HOME, BigDecimal.TEN, 2,
                new BigDecimal(weight));

        assertThat(product.getWeight()).isEqualTo(new BigDecimal(expected));
    }

    @Test
    void createLeavesAMissingWeightEmpty() {
        PhysicalProduct product = PhysicalProduct.create("Mug", "Ceramic", Category.HOME, BigDecimal.TEN, 2, null);

        assertThat(product.getWeight()).isNull();
    }

    @Test
    void changeReplacesThePhysicalDetailsWithTheSameNormalization() {
        PhysicalProduct product = new PhysicalProduct(5L, "Old", "Old", Category.BOOKS, BigDecimal.ONE, true, 2L, 1,
                null);

        product.change("  Lamp  ", "  Warm light  ", Category.HOME, new BigDecimal("12.5"), 7, new BigDecimal("1.2"));

        assertThat(product.getName()).isEqualTo("Lamp");
        assertThat(product.getDescription()).isEqualTo("Warm light");
        assertThat(product.getCategory()).isEqualTo(Category.HOME);
        assertThat(product.getPrice()).isEqualTo(new BigDecimal("12.50"));
        assertThat(product.getStock()).isEqualTo(7);
        assertThat(product.getWeight()).isEqualTo(new BigDecimal("1.200"));
    }

    @Test
    void changeReplacesTheDownloadUrlOfADigitalProduct() {
        DigitalProduct product = new DigitalProduct(5L, "Old", "Old", Category.BOOKS, BigDecimal.ONE, true, 2L,
                "https://downloads.example.com/old.epub");

        product.change(" Guide ", " Updated ", Category.BOOKS, new BigDecimal("18"),
                "https://downloads.example.com/new.epub");

        assertThat(product.getName()).isEqualTo("Guide");
        assertThat(product.getDescription()).isEqualTo("Updated");
        assertThat(product.getPrice()).isEqualTo(new BigDecimal("18.00"));
        assertThat(product.getDownloadUrl()).isEqualTo("https://downloads.example.com/new.epub");
    }

    @Test
    void changeKeepsTheIdVersionAndActiveFlagOfAPhysicalProduct() {
        PhysicalProduct product = new PhysicalProduct(9L, "Lamp", "Lamp", Category.HOME, BigDecimal.ONE, true, 4L,
                1, null);

        product.change("Lamp 2", "Lamp", Category.HOME, BigDecimal.ONE, 5, null);

        assertThat(product.getId()).isEqualTo(9L);
        assertThat(product.getVersion()).isEqualTo(4L);
        assertThat(product.isActive()).isTrue();
    }

    @Test
    void changeKeepsTheIdVersionAndActiveFlagOfADigitalProduct() {
        DigitalProduct product = new DigitalProduct(9L, "Editor", "Editor", Category.SOFTWARE, BigDecimal.ONE, true,
                4L, DOWNLOAD_URL);

        product.change("Editor 2", "Editor", Category.SOFTWARE, BigDecimal.ONE, DOWNLOAD_URL);

        assertThat(product.getId()).isEqualTo(9L);
        assertThat(product.getVersion()).isEqualTo(4L);
        assertThat(product.isActive()).isTrue();
    }

    @ParameterizedTest
    @MethodSource("newProducts")
    void requireTypeAcceptsTheTypeTheProductHas(Product product) {
        assertThatCode(() -> product.requireType(product.getType())).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @MethodSource("productsWithAnotherType")
    void requireTypeRejectsAnotherType(Product product, ProductType type) {
        assertThatThrownBy(() -> product.requireType(type))
                .isInstanceOf(ProductTypeChangeException.class)
                .hasMessage("The type of a product cannot be changed");
    }

    @Test
    void deactivateWithdrawsTheProductAndKeepsItsData() {
        PhysicalProduct product = new PhysicalProduct(3L, "Lamp", "Lamp", Category.HOME, BigDecimal.ONE, true, 1L,
                2, null);

        product.deactivate();

        assertThat(product.isActive()).isFalse();
        assertThat(product.getId()).isEqualTo(3L);
        assertThat(product.getName()).isEqualTo("Lamp");
    }

    @Test
    void decreaseStockBelowTheStockLeavesTheRemainingUnits() {
        PhysicalProduct product = new PhysicalProduct(7L, "Lamp", "Lamp", Category.HOME, BigDecimal.ONE, true, 2L,
                5, null);

        product.decreaseStock(2);

        assertThat(product.getStock()).isEqualTo(3);
    }

    @Test
    void decreaseStockEqualToTheStockLeavesNoUnits() {
        PhysicalProduct product = new PhysicalProduct(7L, "Lamp", "Lamp", Category.HOME, BigDecimal.ONE, true, 2L,
                5, null);

        product.decreaseStock(5);

        assertThat(product.getStock()).isZero();
    }

    @Test
    void decreaseStockAboveTheStockThrowsAndKeepsTheStock() {
        PhysicalProduct product = new PhysicalProduct(7L, "Lamp", "Lamp", Category.HOME, BigDecimal.ONE, true, 2L,
                3, null);

        assertThatThrownBy(() -> product.decreaseStock(4))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessage("Not enough stock of \"Lamp\" (product 7). Units available: 3");
        assertThat(product.getStock()).isEqualTo(3);
    }
}
