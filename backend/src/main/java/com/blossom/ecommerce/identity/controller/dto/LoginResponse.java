package com.blossom.ecommerce.identity.controller.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {
}
