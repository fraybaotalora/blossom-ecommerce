package com.blossom.ecommerce.order.controller.dto;

import com.blossom.ecommerce.shared.web.PageQuery;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** The query parameters of the order history, both optional. */
public record OrderHistoryRequest(
        @Parameter(description = "Zero-based page number")
        @Schema(defaultValue = "0")
        @Min(0) @Max(PageQuery.MAX_PAGE)
        Integer page,
        @Parameter(description = "Orders per page")
        @Schema(defaultValue = "20")
        @Min(1) @Max(PageQuery.MAX_SIZE)
        Integer size) {

    public OrderHistoryRequest {
        page = page == null ? PageQuery.DEFAULT_PAGE : page;
        size = size == null ? PageQuery.DEFAULT_SIZE : size;
    }
}
