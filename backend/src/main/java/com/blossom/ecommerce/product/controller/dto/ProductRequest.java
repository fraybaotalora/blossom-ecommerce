package com.blossom.ecommerce.product.controller.dto;

import com.blossom.ecommerce.product.controller.validation.FieldsMatchProductType;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.ProductType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** The limits are those of the database columns. */
@FieldsMatchProductType
public record ProductRequest(
        @NotNull ProductType type,
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 2000) String description,
        @NotNull Category category,
        @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal price,
        @Min(0) Integer stock,
        @DecimalMin("0") @Digits(integer = 7, fraction = 3) BigDecimal weight,
        @Size(max = 2048) String downloadUrl) {
}
