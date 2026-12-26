package com.blossom.ecommerce.order.service.command;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** What the user wants to buy. Each product appears once. */
public record CreateOrderCommand(Long userId, List<OrderItemCommand> items, UUID idempotencyKey) {

    public CreateOrderCommand {
        // Looked up as null, it would match the orders placed before the key existed.
        Objects.requireNonNull(idempotencyKey, "idempotencyKey");
    }
}
