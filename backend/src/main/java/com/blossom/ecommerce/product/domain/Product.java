package com.blossom.ecommerce.product.domain;

import com.blossom.ecommerce.product.exceptions.ProductTypeChangeException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.Getter;

/** Something the shop sells. A new product has no id or version until it is stored. */
@Getter
public abstract sealed class Product permits PhysicalProduct, DigitalProduct {

    private static final int PRICE_SCALE = 2;

    private final Long id;
    private String name;
    private String description;
    private Category category;
    private BigDecimal price;
    private boolean active;
    private final Long version;

    protected Product(Long id, String name, String description, Category category, BigDecimal price,
            boolean active, Long version) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.price = price;
        this.active = active;
        this.version = version;
    }

    public abstract ProductType getType();

    /**
     * A product keeps the type it was created with.
     *
     * @throws ProductTypeChangeException if the type is a different one
     */
    public void requireType(ProductType type) {
        if (getType() != type) {
            throw new ProductTypeChangeException();
        }
    }

    /** Withdraws the product from the shop. It is kept because past orders refer to it. */
    public void deactivate() {
        active = false;
    }

    protected final void changeDetails(String name, String description, Category category, BigDecimal price) {
        this.name = normalizeText(name);
        this.description = normalizeText(description);
        this.category = category;
        this.price = normalizePrice(price);
    }

    protected static String normalizeText(String text) {
        return text.strip();
    }

    /** Prices are kept with cents, the same as they are stored. */
    protected static BigDecimal normalizePrice(BigDecimal price) {
        return price.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
    }
}
