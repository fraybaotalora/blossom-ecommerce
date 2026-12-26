package com.blossom.ecommerce.identity.exceptions;

import com.blossom.ecommerce.shared.exceptions.DomainException;

/** The email and password do not identify an account. Which one is wrong is never said. */
public class InvalidCredentialsException extends DomainException {

    public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
