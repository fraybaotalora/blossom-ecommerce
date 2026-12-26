package com.blossom.ecommerce.order.service.command;

import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.List;
import org.junit.jupiter.api.Test;

class CreateOrderCommandTest {

    @Test
    void rejectsAMissingIdempotencyKey() {
        List<OrderItemCommand> items = List.of(new OrderItemCommand(1L, 2));

        assertThatNullPointerException().isThrownBy(() -> new CreateOrderCommand(9L, items, null))
                .withMessage("idempotencyKey");
    }
}
