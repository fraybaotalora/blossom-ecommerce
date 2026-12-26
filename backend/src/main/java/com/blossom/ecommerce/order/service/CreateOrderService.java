package com.blossom.ecommerce.order.service;

import com.blossom.ecommerce.order.database.OrderDatabaseService;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.domain.OrderItem;
import com.blossom.ecommerce.order.exceptions.IdempotencyKeyReusedException;
import com.blossom.ecommerce.order.exceptions.ProductNotAvailableException;
import com.blossom.ecommerce.order.service.command.CreateOrderCommand;
import com.blossom.ecommerce.order.service.command.OrderItemCommand;
import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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

    /**
     * Everything or nothing: if any item fails, no order is stored and no stock changes. A command that
     * repeats the idempotency key of an earlier order of the user returns that order and buys nothing.
     */
    @Transactional
    public Order create(CreateOrderCommand command) {
        // Looked up first, so that a repeated purchase does not depend on how the products are now.
        Optional<Order> placed = findPlacedOrder(command);
        if (placed.isPresent()) {
            return placed.get();
        }
        // This must be the first read of the products, so that the stock is the one seen under the lock.
        Map<Long, Product> products = productDatabaseService
                .lockActiveByIds(command.items().stream().map(OrderItemCommand::productId).toList())
                .stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        // Looked up again: an identical request running at the same time holds these locks until it
        // commits, so its order is visible by now and must win over the stock that it left.
        placed = findPlacedOrder(command);
        if (placed.isPresent()) {
            return placed.get();
        }
        List<OrderItem> items = command.items().stream()
                .map(item -> buy(products.get(item.productId()), item))
                .toList();
        Order order = Order.create(command.userId(), items, command.idempotencyKey());
        products.values().stream()
                .filter(PhysicalProduct.class::isInstance)
                .forEach(productDatabaseService::save);
        return orderDatabaseService.save(order);
    }

    /**
     * The order that the user already placed with the key of the command, if any.
     *
     * @throws IdempotencyKeyReusedException if that order bought something else
     */
    private Optional<Order> findPlacedOrder(CreateOrderCommand command) {
        Optional<Order> placed = orderDatabaseService.findByUserIdAndIdempotencyKey(command.userId(),
                command.idempotencyKey());
        if (placed.isPresent() && !placed.get().isSamePurchase(quantitiesByProductId(command))) {
            throw new IdempotencyKeyReusedException();
        }
        return placed;
    }

    private static Map<Long, Integer> quantitiesByProductId(CreateOrderCommand command) {
        return command.items().stream()
                .collect(Collectors.toMap(OrderItemCommand::productId, OrderItemCommand::quantity, Integer::sum));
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
