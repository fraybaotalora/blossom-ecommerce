package com.blossom.ecommerce.identity.domain;

public record IssuedToken(String accessToken, long expiresInSeconds) {
}
