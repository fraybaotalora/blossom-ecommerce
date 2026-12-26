package com.blossom.ecommerce.order.exceptions;

import com.blossom.ecommerce.shared.exceptions.UnprocessableException;

/** The user already placed an order with this key, and it bought something else. */
public class IdempotencyKeyReusedException extends UnprocessableException {

    public IdempotencyKeyReusedException() {
        super("The Idempotency-Key was already used for an order with different products or quantities");
    }
}
