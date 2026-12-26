package com.blossom.ecommerce.shared.domain;

/** A request that breaks a business rule. Subclasses describe more specific cases. */
public class DomainException extends RuntimeException {

    public DomainException(String message) {
        super(message);
    }
}
