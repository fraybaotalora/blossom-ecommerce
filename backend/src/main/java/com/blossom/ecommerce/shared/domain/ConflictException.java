package com.blossom.ecommerce.shared.domain;

/** The operation clashes with the current state of a resource. */
public class ConflictException extends DomainException {

    public ConflictException(String message) {
        super(message);
    }
}
