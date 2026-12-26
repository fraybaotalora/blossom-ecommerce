package com.blossom.ecommerce.shared.exceptions;

/** A requested resource does not exist. */
public class NotFoundException extends DomainException {

    public NotFoundException(String message) {
        super(message);
    }
}
