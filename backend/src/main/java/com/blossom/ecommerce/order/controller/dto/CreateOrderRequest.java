package com.blossom.ecommerce.order.controller.dto;

import com.blossom.ecommerce.order.controller.validation.DistinctProducts;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** The products to buy. Prices and names are never taken from the client. */
public record CreateOrderRequest(
        @NotNull @Size(min = 1, max = CreateOrderRequest.MAX_ITEMS) @DistinctProducts
        List<@NotNull @Valid OrderItemRequest> items) {

    static final int MAX_ITEMS = 50;
}
