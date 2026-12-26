package com.blossom.ecommerce.order.database;

import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.shared.web.PageQuery;
import com.blossom.ecommerce.shared.web.PageResult;

public interface OrderDatabaseService {

    /** Stores a new order with its items. */
    Order save(Order order);

    /** The orders of a user, newest first. */
    PageResult<Order> findByUserId(Long userId, PageQuery page);
}
