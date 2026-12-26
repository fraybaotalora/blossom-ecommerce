package com.blossom.ecommerce.product.controller.dto;

import com.blossom.ecommerce.product.controller.validation.ValidPriceRange;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.shared.web.PageQuery;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * The query parameters of a product search, all optional. An empty one counts as absent. The prices
 * have the limits of the database column.
 */
@ValidPriceRange
public record ProductSearchRequest(
        @Parameter(description = "Text that the name contains, ignoring case")
        // The database cannot store the null character, so it cannot compare with it either.
        @Size(max = 200) @Pattern(regexp = "[^\\x00]*", message = "must not contain null characters")
        String name,
        @Parameter(description = "Exact category")
        Category category,
        @Parameter(description = "Lowest price, inclusive")
        @DecimalMin("0") @Digits(integer = 10, fraction = 2)
        BigDecimal minPrice,
        @Parameter(description = "Highest price, inclusive; not less than minPrice")
        @DecimalMin("0") @Digits(integer = 10, fraction = 2)
        BigDecimal maxPrice,
        @Parameter(description = "Zero-based page number")
        @Schema(defaultValue = "0")
        @Min(0) @Max(ProductSearchRequest.MAX_PAGE)
        Integer page,
        @Parameter(description = "Products per page")
        @Schema(defaultValue = "20")
        @Min(1) @Max(PageQuery.MAX_SIZE)
        Integer size) {

    /** The position of the first result of any page up to this one fits in an int, as queries require. */
    static final int MAX_PAGE = Integer.MAX_VALUE / PageQuery.MAX_SIZE;

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;

    public ProductSearchRequest {
        name = name == null || name.isBlank() ? null : name.strip();
        page = page == null ? DEFAULT_PAGE : page;
        size = size == null ? DEFAULT_SIZE : size;
    }
}
