package com.blossom.ecommerce.order.exceptions;

import com.blossom.ecommerce.shared.exceptions.ConflictException;

/** An order asks for a product that does not exist or is no longer sold. Which of the two is never said. */
public class ProductNotAvailableException extends ConflictException {

    public ProductNotAvailableException(Long productId) {
        super("Product " + productId + " is not available");
    }
}
