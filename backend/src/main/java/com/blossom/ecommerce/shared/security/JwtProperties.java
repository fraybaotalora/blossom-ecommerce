package com.blossom.ecommerce.shared.security;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security.jwt")
public record JwtProperties(String secret, Duration expiration, String issuer) {

    public JwtProperties {
        if (expiration == null || expiration.toSeconds() <= 0) {
            throw new IllegalArgumentException("The token expiration must be at least one second");
        }
    }

    /** Keeps the secret out of logs. */
    @Override
    public String toString() {
        return "JwtProperties[expiration=" + expiration + ", issuer=" + issuer + "]";
    }
}
