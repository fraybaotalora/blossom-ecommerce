package com.blossom.ecommerce.product.domain;

import java.math.BigDecimal;
import lombok.Getter;

/** A product that is downloaded, so it has no stock. */
@Getter
public final class DigitalProduct extends Product {

    private String downloadUrl;

    // A domain class has a single constructor with all its fields.
    @SuppressWarnings("java:S107")
    public DigitalProduct(Long id, String name, String description, Category category, BigDecimal price,
            boolean active, Long version, String downloadUrl) {
        super(id, name, description, category, price, active, version);
        this.downloadUrl = downloadUrl;
    }

    public static DigitalProduct create(String name, String description, Category category, BigDecimal price,
            String downloadUrl) {
        return new DigitalProduct(null, normalizeText(name), normalizeText(description), category,
                normalizePrice(price), true, null, downloadUrl);
    }

    /** Replaces everything an administrator can edit. */
    public void change(String name, String description, Category category, BigDecimal price, String downloadUrl) {
        changeDetails(name, description, category, price);
        this.downloadUrl = downloadUrl;
    }

    @Override
    public ProductType getType() {
        return ProductType.DIGITAL;
    }
}
