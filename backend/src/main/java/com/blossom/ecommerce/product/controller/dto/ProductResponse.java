package com.blossom.ecommerce.product.controller.dto;

import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.ProductType;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;

/** Fields that do not apply to the product, or that the caller may not see, are left out. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProductResponse(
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
