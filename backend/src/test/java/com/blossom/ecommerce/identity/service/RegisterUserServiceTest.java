package com.blossom.ecommerce.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecommerce.identity.database.UserDatabaseService;
import com.blossom.ecommerce.identity.domain.Role;
import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.identity.security.PasswordHasher;
import com.blossom.ecommerce.identity.service.command.RegisterUserCommand;
import com.blossom.ecommerce.shared.exceptions.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RegisterUserServiceTest {

    @Mock
    private UserDatabaseService userDatabaseService;

    @Mock
    private PasswordHasher passwordHasher;

    @InjectMocks
    private RegisterUserService registerUserService;

    @Test
    void savesTheHashAndNeverThePassword() {
        User saved = new User(7L, "jane@example.com", "hashed", "Jane", Role.CUSTOMER);
        when(passwordHasher.hash("secret-password")).thenReturn("hashed");
        when(userDatabaseService.save(any())).thenReturn(saved);

        User result = registerUserService.register(command(" Jane@Example.com"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDatabaseService).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("jane@example.com");
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(captor.getValue().getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(result).isSameAs(saved);
    }

    @Test
    void rejectsATakenEmail() {
        when(userDatabaseService.existsByEmail("jane@example.com")).thenReturn(true);
        RegisterUserCommand command = command("JANE@example.com");

        assertThatThrownBy(() -> registerUserService.register(command)).isInstanceOf(ConflictException.class);
        verify(userDatabaseService, never()).save(any());
    }

    @Test
    void keepsThePasswordOutOfTheCommandText() {
        assertThat(command("jane@example.com").toString()).doesNotContain("secret-password");
    }

    private static RegisterUserCommand command(String email) {
        return new RegisterUserCommand("Jane", email, "secret-password");
    }
}
