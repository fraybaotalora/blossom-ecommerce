package com.blossom.ecommerce.order.domain;

import com.blossom.ecommerce.shared.exceptions.DomainException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.Getter;

/** A purchase made by a user. A new order has no id until it is stored. */
@Getter
public final class Order {

    private final Long id;
    private final Long userId;
    private final Instant createdAt;
    private final List<OrderItem> items;

    public Order(Long id, Long userId, Instant createdAt, List<OrderItem> items) {
        this.id = id;
        this.userId = userId;
        this.createdAt = createdAt;
        this.items = List.copyOf(items);
    }

    /**
     * An order placed now.
     *
     * @throws DomainException if it has no items or lists a product twice
     */
    public static Order create(Long userId, List<OrderItem> items) {
        if (items.isEmpty()) {
            throw new DomainException("An order needs at least one item");
        }
        if (items.stream().map(OrderItem::getProductId).distinct().count() != items.size()) {
            throw new DomainException("An order cannot list a product twice");
        }
        // The database keeps microseconds, so a finer value would differ from the one read back.
        return new Order(null, userId, Instant.now().truncatedTo(ChronoUnit.MICROS), items);
    }

    public BigDecimal total() {
        return items.stream().map(OrderItem::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
