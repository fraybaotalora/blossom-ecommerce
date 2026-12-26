package com.blossom.ecommerce.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.blossom.ecommerce.identity.database.UserDatabaseService;
import com.blossom.ecommerce.identity.domain.IssuedToken;
import com.blossom.ecommerce.identity.domain.Role;
import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.identity.exceptions.InvalidCredentialsException;
import com.blossom.ecommerce.identity.security.PasswordHasher;
import com.blossom.ecommerce.identity.security.TokenIssuer;
import com.blossom.ecommerce.identity.service.command.LoginCommand;
import com.blossom.ecommerce.identity.service.result.LoginResult;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LoginUserServiceTest {

    private static final User USER = new User(7L, "jane@example.com", "stored-hash", "Jane", Role.CUSTOMER);

    @Mock
    private UserDatabaseService userDatabaseService;

    @Mock
    private PasswordHasher passwordHasher;

    @Mock
    private TokenIssuer tokenIssuer;

    private LoginUserService loginUserService;

    @BeforeEach
    void setUp() {
        when(passwordHasher.hash(anyString())).thenReturn("unknown-user-hash");
        loginUserService = new LoginUserService(userDatabaseService, passwordHasher, tokenIssuer);
    }

    @Test
    void issuesATokenForValidCredentials() {
        IssuedToken token = new IssuedToken("token", 3600);
        when(userDatabaseService.findByEmail("jane@example.com")).thenReturn(Optional.of(USER));
        when(passwordHasher.matches("right-password", "stored-hash")).thenReturn(true);
        when(tokenIssuer.issue(USER)).thenReturn(token);

        LoginResult result = loginUserService.login(new LoginCommand(" JANE@example.com ", "right-password"));

        assertThat(result).isEqualTo(new LoginResult(USER, token));
    }

    @Test
    void rejectsAWrongPassword() {
        when(userDatabaseService.findByEmail("jane@example.com")).thenReturn(Optional.of(USER));
        LoginCommand command = new LoginCommand("jane@example.com", "wrong-password");

        assertThatThrownBy(() -> loginUserService.login(command))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
        verifyNoInteractions(tokenIssuer);
    }

    @Test
    void comparesAHashForAnUnknownEmailToo() {
        when(userDatabaseService.findByEmail("nobody@example.com")).thenReturn(Optional.empty());
        LoginCommand command = new LoginCommand("nobody@example.com", "any-password");

        assertThatThrownBy(() -> loginUserService.login(command))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
        verify(passwordHasher).matches("any-password", "unknown-user-hash");
        verifyNoInteractions(tokenIssuer);
        assertThat(command.toString()).doesNotContain("any-password");
    }
}
