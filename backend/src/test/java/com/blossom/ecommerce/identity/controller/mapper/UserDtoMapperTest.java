package com.blossom.ecommerce.identity.controller.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.identity.controller.dto.LoginRequest;
import com.blossom.ecommerce.identity.controller.dto.LoginResponse;
import com.blossom.ecommerce.identity.controller.dto.RegisterRequest;
import com.blossom.ecommerce.identity.controller.dto.UserResponse;
import com.blossom.ecommerce.identity.domain.IssuedToken;
import com.blossom.ecommerce.identity.domain.Role;
import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.identity.service.command.LoginCommand;
import com.blossom.ecommerce.identity.service.command.RegisterUserCommand;
import com.blossom.ecommerce.identity.service.result.LoginResult;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class UserDtoMapperTest {

    private final UserDtoMapper mapper = Mappers.getMapper(UserDtoMapper.class);

    @Test
    void mapsRegisterRequestToCommandKeepingEveryField() {
        RegisterRequest request = new RegisterRequest("Jane Doe", "jane@example.com", "correct-horse-battery");

        RegisterUserCommand command = mapper.toCommand(request);

        assertThat(command.name()).isEqualTo("Jane Doe");
        assertThat(command.email()).isEqualTo("jane@example.com");
        assertThat(command.password()).isEqualTo("correct-horse-battery");
    }

    @Test
    void mapsLoginRequestToCommandKeepingEveryField() {
        LoginRequest request = new LoginRequest("jane@example.com", "correct-horse-battery");

        LoginCommand command = mapper.toCommand(request);

        assertThat(command.email()).isEqualTo("jane@example.com");
        assertThat(command.password()).isEqualTo("correct-horse-battery");
    }

    @Test
    void mapsUserToResponseKeepingEveryField() {
        User user = new User(8L, "jane@example.com", "stored-hash", "Jane Doe", Role.CUSTOMER);

        UserResponse response = mapper.toResponse(user);

        assertThat(response.id()).isEqualTo(8L);
        assertThat(response.name()).isEqualTo("Jane Doe");
        assertThat(response.email()).isEqualTo("jane@example.com");
        assertThat(response.role()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void mapsLoginResultToResponseWithBearerTokenAndExpiry() {
        User user = new User(8L, "admin@example.com", "stored-hash", "Admin", Role.ADMIN);
        LoginResult result = new LoginResult(user, new IssuedToken("token-value", 3600));

        LoginResponse response = mapper.toResponse(result);

        assertThat(response.accessToken()).isEqualTo("token-value");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
        assertThat(response.user().id()).isEqualTo(8L);
        assertThat(response.user().email()).isEqualTo("admin@example.com");
        assertThat(response.user().role()).isEqualTo(Role.ADMIN);
    }
}
