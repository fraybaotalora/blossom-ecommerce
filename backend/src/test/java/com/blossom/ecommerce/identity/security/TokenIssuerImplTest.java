package com.blossom.ecommerce.identity.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.identity.domain.IssuedToken;
import com.blossom.ecommerce.identity.domain.Role;
import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.shared.security.JwtProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Duration;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class TokenIssuerImplTest {

    private final SecretKey key = new SecretKeySpec(new byte[32], "HmacSHA256");
    private final TokenIssuerImpl issuer = new TokenIssuerImpl(
            new NimbusJwtEncoder(new ImmutableSecret<>(key)),
            new JwtProperties(null, Duration.ofMinutes(15), "test-issuer"));

    @Test
    void issuesASignedTokenWithTheUserAndRole() {
        User user = new User(42L, "admin@example.com", "hash", "Admin", Role.ADMIN);

        IssuedToken token = issuer.issue(user);

        Jwt jwt = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build()
                .decode(token.accessToken());
        assertThat(token.expiresInSeconds()).isEqualTo(900);
        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("role")).isEqualTo("ADMIN");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("test-issuer");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
        assertThat(jwt.getClaims()).doesNotContainKeys("email", "name");
    }
}
