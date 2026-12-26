package com.blossom.ecommerce.identity.exceptions;

import com.blossom.ecommerce.shared.exceptions.ConflictException;

/** Another account already uses the email. */
public class EmailAlreadyRegisteredException extends ConflictException {

    public EmailAlreadyRegisteredException() {
        super("Email is already registered");
    }
}
