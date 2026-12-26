package com.blossom.ecommerce.order.service.command;

public record OrderItemCommand(Long productId, int quantity) {
}
