package com.blossom.ecommerce.identity.controller.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.identity.security.PasswordHasherImpl;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PasswordValidationTest {

    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = FACTORY.getValidator();

    @AfterAll
    static void close() {
        FACTORY.close();
    }

    static Stream<Arguments> passwords() {
        return Stream.of(
                Arguments.of("1234567", false),
                Arguments.of("12345678", true),
                Arguments.of("a".repeat(72), true),
                Arguments.of("a".repeat(73), false),
                // Two bytes each in UTF-8.
                Arguments.of("\u00e9".repeat(36), true),
                Arguments.of("\u00e9".repeat(37), false),
                Arguments.of("        ", false),
                Arguments.of(null, false));
    }

    @ParameterizedTest
    @MethodSource("passwords")
    void validatesTheRegistrationPassword(String password, boolean valid) {
        RegisterRequest request = new RegisterRequest("Jane", "jane@example.com", password);

        assertThat(VALIDATOR.validate(request).isEmpty()).isEqualTo(valid);
    }

    @Test
    void acceptsTheLongestPasswordInTheHasher() {
        PasswordHasherImpl hasher = new PasswordHasherImpl();
        String password = "\u00e9".repeat(36);

        String hash = hasher.hash(password);

        assertThat(hash).startsWith("$2a$").doesNotContain(password);
        assertThat(hasher.matches(password, hash)).isTrue();
        assertThat(hasher.matches("another-password", hash)).isFalse();
    }

    @Test
    void stripsTheEmailAndKeepsThePasswordOutOfTheRequestText() {
        RegisterRequest register = new RegisterRequest("Jane", " jane@example.com ", "secret-password");
        LoginRequest login = new LoginRequest("jane@example.com", "secret-password");

        assertThat(register.email()).isEqualTo("jane@example.com");
        assertThat(register.toString()).doesNotContain("secret-password");
        assertThat(login.toString()).doesNotContain("secret-password");
    }
}
