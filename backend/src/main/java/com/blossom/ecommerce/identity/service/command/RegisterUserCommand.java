package com.blossom.ecommerce.identity.service.command;

public record RegisterUserCommand(String name, String email, String password) {

    /** Keeps the password out of logs. */
    @Override
    public String toString() {
        return "RegisterUserCommand[name=" + name + ", email=" + email + "]";
    }
}
