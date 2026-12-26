package com.blossom.ecommerce.order.service;

import com.blossom.ecommerce.order.database.OrderDatabaseService;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.shared.web.PageQuery;
import com.blossom.ecommerce.shared.web.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetMyOrdersService {

    private final OrderDatabaseService orderDatabaseService;

    @Transactional(readOnly = true)
    public PageResult<Order> get(Long userId, PageQuery page) {
        return orderDatabaseService.findByUserId(userId, page);
    }
}
