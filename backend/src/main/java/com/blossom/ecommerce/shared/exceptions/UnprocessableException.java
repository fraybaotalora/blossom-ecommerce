package com.blossom.ecommerce.shared.exceptions;

/** A well-formed request that cannot be carried out as it is. */
public class UnprocessableException extends DomainException {

    public UnprocessableException(String message) {
        super(message);
    }
}
