package com.blossom.ecommerce.identity.controller.dto;

import com.blossom.ecommerce.identity.controller.validation.MaxUtf8Bytes;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank String email,
        @NotBlank @MaxUtf8Bytes(72) String password) {

    /** Keeps the password out of logs. */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
