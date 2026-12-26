package com.blossom.ecommerce.product.domain;

import com.blossom.ecommerce.product.exceptions.InsufficientStockException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.Getter;

/** A product that is shipped, so it has a limited stock. The weight is optional. */
@Getter
public final class PhysicalProduct extends Product {

    private static final int WEIGHT_SCALE = 3;

    private int stock;
    private BigDecimal weight;

    // A domain class has a single constructor with all its fields.
    @SuppressWarnings("java:S107")
    public PhysicalProduct(Long id, String name, String description, Category category, BigDecimal price,
            boolean active, Long version, int stock, BigDecimal weight) {
        super(id, name, description, category, price, active, version);
        this.stock = stock;
        this.weight = weight;
    }

    public static PhysicalProduct create(String name, String description, Category category, BigDecimal price,
            int stock, BigDecimal weight) {
        return new PhysicalProduct(null, normalizeText(name), normalizeText(description), category,
                normalizePrice(price), true, null, stock, normalizeWeight(weight));
    }

    /** Replaces everything an administrator can edit. */
    public void change(String name, String description, Category category, BigDecimal price, int stock,
            BigDecimal weight) {
        changeDetails(name, description, category, price);
        this.stock = stock;
        this.weight = normalizeWeight(weight);
    }

    /**
     * Takes sold units out of the stock.
     *
     * @throws InsufficientStockException if there are fewer units than asked for
     */
    public void decreaseStock(int quantity) {
        if (quantity > stock) {
            throw new InsufficientStockException(getId(), getName(), stock);
        }
        stock -= quantity;
    }

    @Override
    public ProductType getType() {
        return ProductType.PHYSICAL;
    }

    private static BigDecimal normalizeWeight(BigDecimal weight) {
        return weight == null ? null : weight.setScale(WEIGHT_SCALE, RoundingMode.HALF_UP);
    }
}
