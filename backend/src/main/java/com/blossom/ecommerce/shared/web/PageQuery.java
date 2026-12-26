package com.blossom.ecommerce.shared.web;

import com.blossom.ecommerce.shared.exceptions.DomainException;

/** A zero-based page request. */
public record PageQuery(int page, int size) {

    public static final int MAX_SIZE = 100;

    public PageQuery {
        if (page < 0) {
            throw new DomainException("Page index must not be negative");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new DomainException("Page size must be between 1 and " + MAX_SIZE);
        }
    }
}
