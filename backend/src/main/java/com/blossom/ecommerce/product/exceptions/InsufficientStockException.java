package com.blossom.ecommerce.product.exceptions;

import com.blossom.ecommerce.shared.exceptions.ConflictException;

/** More units were asked for than are in stock. */
public class InsufficientStockException extends ConflictException {

    public InsufficientStockException(Long productId, String productName, int available) {
        super("Not enough stock of \"" + productName + "\" (product " + productId + "). Units available: "
                + available);
    }
}
