package com.blossom.ecommerce.product.exceptions;

import com.blossom.ecommerce.shared.exceptions.NotFoundException;

/** The product does not exist or is no longer sold. Which of the two is never said. */
public class ProductNotFoundException extends NotFoundException {

    public ProductNotFoundException() {
        super("Product not found");
    }
}
