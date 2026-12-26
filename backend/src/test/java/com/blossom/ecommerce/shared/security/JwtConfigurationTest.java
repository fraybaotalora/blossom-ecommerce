package com.blossom.ecommerce.shared.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class JwtConfigurationTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void generatesARandomKeyWhenTheSecretIsNotSet(String secret) {
        SecretKey first = JwtConfiguration.secretKey(secret);
        SecretKey second = JwtConfiguration.secretKey(secret);

        assertThat(first.getEncoded()).hasSize(32).isNotEqualTo(second.getEncoded());
    }

    @Test
    void rejectsAShortSecret() {
        String secret = "a".repeat(31);

        assertThatThrownBy(() -> JwtConfiguration.secretKey(secret))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("JWT_SECRET must be at least 32 bytes long");
    }

    @Test
    void usesAValidSecretAsItIs() {
        String secret = "a".repeat(32);

        assertThat(JwtConfiguration.secretKey(secret).getEncoded())
                .isEqualTo(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void rejectsAnExpirationThatIsNotPositive() {
        assertThatThrownBy(() -> new JwtProperties("", Duration.ZERO, "issuer"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void keepsTheSecretOutOfTheText() {
        JwtProperties properties = new JwtProperties("do-not-print", Duration.ofHours(1), "issuer");

        assertThat(properties.toString()).doesNotContain("do-not-print");
    }
}
