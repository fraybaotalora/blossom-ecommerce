package com.blossom.ecommerce.product.service.command;

import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.ProductType;
import java.math.BigDecimal;

/** Stock and weight apply to physical products, the download URL to digital ones. */
public record CreateProductCommand(
        ProductType type,
        String name,
        String description,
        Category category,
        BigDecimal price,
        Integer stock,
        BigDecimal weight,
        String downloadUrl) {
}
