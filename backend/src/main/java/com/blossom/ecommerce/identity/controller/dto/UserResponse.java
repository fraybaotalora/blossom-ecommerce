package com.blossom.ecommerce.identity.controller.dto;

import com.blossom.ecommerce.identity.domain.Role;

public record UserResponse(Long id, String name, String email, Role role) {
}
