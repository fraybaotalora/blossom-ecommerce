package com.blossom.ecommerce.order.service;

import com.blossom.ecommerce.order.database.OrderDatabaseService;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.domain.OrderItem;
import com.blossom.ecommerce.order.exceptions.ProductNotAvailableException;
import com.blossom.ecommerce.order.service.command.CreateOrderCommand;
import com.blossom.ecommerce.order.service.command.OrderItemCommand;
import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateOrderService {

    private final ProductDatabaseService productDatabaseService;
    private final OrderDatabaseService orderDatabaseService;

    /** Everything or nothing: if any item fails, no order is stored and no stock changes. */
    @Transactional
    public Order create(CreateOrderCommand command) {
        // This must be the first read of the products, so that the stock is the one seen under the lock.
        Map<Long, Product> products = productDatabaseService
                .lockActiveByIds(command.items().stream().map(OrderItemCommand::productId).toList())
                .stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        List<OrderItem> items = command.items().stream()
                .map(item -> buy(products.get(item.productId()), item))
                .toList();
        Order order = Order.create(command.userId(), items);
        products.values().stream()
                .filter(PhysicalProduct.class::isInstance)
                .forEach(productDatabaseService::save);
        return orderDatabaseService.save(order);
    }

    private static OrderItem buy(Product product, OrderItemCommand item) {
        if (product == null) {
            throw new ProductNotAvailableException(item.productId());
        }
        // Digital products have no stock to take from.
        if (product instanceof PhysicalProduct physical) {
            physical.decreaseStock(item.quantity());
        }
        return OrderItem.create(product, item.quantity());
    }
}
