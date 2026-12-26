package com.blossom.ecommerce.identity.domain;

import java.util.Locale;
import lombok.Getter;

@Getter
public class User {

    private final Long id;
    private final String email;
    private final String passwordHash;
    private final String name;
    private final Role role;

    public User(Long id, String email, String passwordHash, String name, Role role) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
        this.role = role;
    }

    /** A new account. Self-registration always creates a customer. */
    public static User register(String email, String passwordHash, String name) {
        return new User(null, normalizeEmail(email), passwordHash, name.strip(), Role.CUSTOMER);
    }

    /** Emails identify accounts regardless of case and surrounding spaces. */
    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
