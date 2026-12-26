package com.blossom.ecommerce.order.controller.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OrderItemRequest(
        @NotNull Long productId,
        @NotNull @Min(1) @Max(OrderItemRequest.MAX_QUANTITY) Integer quantity) {

    static final int MAX_QUANTITY = 1000;
}
