package com.blossom.ecommerce.integration;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Duration;
import java.time.Instant;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Import(SecurityIT.DenyingController.class)
class SecurityIT extends AbstractIntegrationTest {

    private static final String PROTECTED_PATH = "/api/orders/me";
    private static final String ISSUER = "blossom-ecommerce";
    // No product has this id, so letting a request through never changes the shared data.
    private static final String UNKNOWN_PRODUCT_PATH = "/api/products/999999999";

    @Autowired
    private JwtEncoder jwtEncoder;

    @ParameterizedTest
    @CsvSource({
        "GET, /api/orders/me",
        "POST, /api/orders",
        "POST, /api/products",
        "PUT, /api/products/1",
        "DELETE, /api/products/1",
        "GET, /api/unknown"
    })
    void requiresAToken(String method, String path) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), path))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @ParameterizedTest
    @CsvSource({
        "POST, /api/products",
        "PUT, /api/products/1",
        "PATCH, /api/products/1",
        "DELETE, /api/products/1"
    })
    void forbidsProductWritesToCustomers(String method, String path) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), path).header(HttpHeaders.AUTHORIZATION,
                        bearer(jwtEncoder, "CUSTOMER", ISSUER, Instant.now().plusSeconds(60))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void letsAdministratorsPastTheProductRules() throws Exception {
        // The 404 comes from the application, so the security filters allowed the request.
        mockMvc.perform(request(HttpMethod.DELETE, UNKNOWN_PRODUCT_PATH).header(HttpHeaders.AUTHORIZATION,
                        bearer(jwtEncoder, "ADMIN", ISSUER, Instant.now().plusSeconds(60))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product not found"));
    }

    @Test
    void allowsReadingProductsWithoutAToken() throws Exception {
        mockMvc.perform(get("/api/products/1")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"not-a-token", "aaa.bbb.ccc"})
    void rejectsAMalformedToken(String token) throws Exception {
        assertRejected("Bearer " + token);
    }

    @Test
    void rejectsAnExpiredToken() throws Exception {
        // Beyond the clock skew tolerated by the validator.
        Instant expiredAt = Instant.now().minus(Duration.ofMinutes(5));

        assertRejected(bearer(jwtEncoder, "CUSTOMER", ISSUER, expiredAt));
    }

    @Test
    void rejectsATokenSignedWithAnotherKey() throws Exception {
        JwtEncoder stranger = new NimbusJwtEncoder(
                new ImmutableSecret<>(new SecretKeySpec(new byte[32], "HmacSHA256")));

        assertRejected(bearer(stranger, "ADMIN", ISSUER, Instant.now().plusSeconds(60)));
    }

    @Test
    void rejectsATokenFromAnotherIssuer() throws Exception {
        assertRejected(bearer(jwtEncoder, "CUSTOMER", "someone-else", Instant.now().plusSeconds(60)));
    }

    @Test
    void answersForbiddenWhenAControllerDeniesAccess() throws Exception {
        mockMvc.perform(get("/test/denied").header(HttpHeaders.AUTHORIZATION,
                        bearer(jwtEncoder, "CUSTOMER", ISSUER, Instant.now().plusSeconds(60))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void publishesTheApiDocumentation() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Blossom E-commerce API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.security[0].bearerAuth").exists())
                // An empty list overrides the global requirement.
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/auth/register'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/auth/register'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/auth/register'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.responses['401']").exists());
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith("/swagger-ui/")));
        mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    private void assertRejected(String authorization) throws Exception {
        mockMvc.perform(get(PROTECTED_PATH).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer error=\"invalid_token\"")))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    private static String bearer(JwtEncoder encoder, String role, String issuer, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("1")
                .issuedAt(expiresAt.minus(Duration.ofMinutes(10)))
                .expiresAt(expiresAt)
                .claim("role", role)
                .build();
        JwsHeader jwsHeader = JwsHeader.with(MacAlgorithm.HS256).build();
        return "Bearer " + encoder.encode(JwtEncoderParameters.from(jwsHeader, claims)).getTokenValue();
    }

    @RestController
    static class DenyingController {

        @GetMapping("/test/denied")
        void denied() {
            throw new AccessDeniedException("Denied");
        }
    }
}
