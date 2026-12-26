package com.blossom.ecommerce.order.domain;

import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.shared.exceptions.DomainException;
import java.math.BigDecimal;
import lombok.Getter;

/**
 * One product of an order, with the name and price it had when it was bought. A new item has no id
 * until it is stored.
 */
@Getter
public final class OrderItem {

    private final Long id;
    private final Long productId;
    private final String productName;
    private final BigDecimal unitPrice;
    private final int quantity;

    public OrderItem(Long id, Long productId, String productName, BigDecimal unitPrice, int quantity) {
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    /** Copies the current name and price, so later changes to the product do not alter the order. */
    public static OrderItem create(Product product, int quantity) {
        if (quantity < 1) {
            throw new DomainException("The quantity must be at least 1");
        }
        return new OrderItem(null, product.getId(), product.getName(), product.getPrice(), quantity);
    }

    public BigDecimal subtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
