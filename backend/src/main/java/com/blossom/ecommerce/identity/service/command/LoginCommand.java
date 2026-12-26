package com.blossom.ecommerce.identity.service.command;

public record LoginCommand(String email, String password) {

    /** Keeps the password out of logs. */
    @Override
    public String toString() {
        return "LoginCommand[email=" + email + "]";
    }
}
