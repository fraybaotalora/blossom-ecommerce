package com.blossom.ecommerce.order.service.command;

import java.util.List;

/** What the user wants to buy. Each product appears once. */
public record CreateOrderCommand(Long userId, List<OrderItemCommand> items) {
}
