package com.blossom.ecommerce.product.service.command;

import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.ProductType;
import java.math.BigDecimal;

/** The new state of a product. The type is only there to check that it has not changed. */
public record UpdateProductCommand(
        Long id,
        ProductType type,
        String name,
        String description,
        Category category,
        BigDecimal price,
        Integer stock,
        BigDecimal weight,
        String downloadUrl) {
}
