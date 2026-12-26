package com.blossom.ecommerce.order.database;

import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.shared.web.PageQuery;
import com.blossom.ecommerce.shared.web.PageResult;
import java.util.Optional;
import java.util.UUID;

public interface OrderDatabaseService {

    /**
     * Stores a new order with its items.
     *
     * @throws com.blossom.ecommerce.order.exceptions.IdempotencyKeyReusedException if another order of the
     *         user already has its idempotency key
     */
    Order save(Order order);

    Optional<Order> findByUserIdAndIdempotencyKey(Long userId, UUID idempotencyKey);

    /** The orders of a user, newest first. */
    PageResult<Order> findByUserId(Long userId, PageQuery page);
}
