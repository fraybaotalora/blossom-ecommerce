package com.blossom.ecommerce.order.controller.dto;

import java.math.BigDecimal;

/** The name and price are those of the moment of the purchase. */
public record OrderItemResponse(
        Long productId,
        String productName,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal subtotal) {
}
