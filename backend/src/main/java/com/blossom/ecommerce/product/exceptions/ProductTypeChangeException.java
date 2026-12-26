package com.blossom.ecommerce.product.exceptions;

import com.blossom.ecommerce.shared.exceptions.ConflictException;

/** An update tried to turn a product into another type. */
public class ProductTypeChangeException extends ConflictException {

    public ProductTypeChangeException() {
        super("The type of a product cannot be changed");
    }
}
