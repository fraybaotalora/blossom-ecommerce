package com.blossom.ecommerce.identity.controller.dto;

import com.blossom.ecommerce.identity.controller.validation.MaxUtf8Bytes;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        // BCrypt only reads the first 72 bytes.
        @NotBlank
        @Size(min = 8, message = "must be at least {min} characters long")
        @MaxUtf8Bytes(72)
        String password) {

    public RegisterRequest {
        // Surrounding spaces must not make a valid address fail validation.
        email = email == null ? null : email.strip();
    }

    /** Keeps the password out of logs. */
    @Override
    public String toString() {
        return "RegisterRequest[name=" + name + ", email=" + email + "]";
    }
}
