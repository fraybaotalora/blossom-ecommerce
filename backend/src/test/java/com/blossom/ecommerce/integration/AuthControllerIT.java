package com.blossom.ecommerce.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.blossom.ecommerce.identity.database.UserDatabaseService;
import com.blossom.ecommerce.identity.domain.Role;
import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.shared.exceptions.ConflictException;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/** Every test is rolled back, so the shared database keeps only the seed data. */
@Transactional
class AuthControllerIT extends AbstractIntegrationTest {

    private static final String PASSWORD = "a-valid-password";

    @Autowired
    private UserDatabaseService userDatabaseService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void registersACustomerWithoutExposingThePassword() throws Exception {
        register("Jane Doe", " Jane@Example.com ", PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Jane Doe"))
                .andExpect(jsonPath("$.email").value("jane@example.com"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        assertThat(jdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE email = 'jane@example.com'", String.class))
                .startsWith("$2a$")
                .doesNotContain(PASSWORD);
    }

    @Test
    void ignoresARoleSentByTheClient() throws Exception {
        postJson("/api/auth/register", """
                {"name": "Jane", "email": "jane@example.com", "password": "%s", "role": "ADMIN"}
                """.formatted(PASSWORD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void rejectsAnEmailThatDiffersOnlyInCase() throws Exception {
        register("Jane", "jane@example.com", PASSWORD).andExpect(status().isCreated());

        register("Other", "JANE@Example.COM", PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Email is already registered"));
    }

    // What happens when two registrations pass the existence check at the same time.
    @Test
    void reportsAConflictWhenTheUniqueConstraintCatchesTheDuplicate() {
        User duplicate = new User(null, "admin@blossom.demo", "hash", "Copy", Role.CUSTOMER);

        assertThatThrownBy(() -> userDatabaseService.save(duplicate))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Email is already registered");
    }

    @Test
    void reportsInvalidFieldsInEnglish() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "es")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": " ", "email": "not-an-email", "password": "short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("name", "email", "password")))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message",
                        containsInAnyOrder("must not be blank")))
                .andExpect(jsonPath("$.errors[?(@.field == 'password')].message",
                        containsInAnyOrder("must be at least 8 characters long")));
    }

    @Test
    void rejectsAPasswordLongerThanBcryptReads() throws Exception {
        register("Jane", "jane@example.com", "a".repeat(73))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("password"));
        login("jane@example.com", "a".repeat(73)).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @CsvSource({
        "admin@blossom.demo, Admin123!, ADMIN",
        "customer@blossom.demo, Customer123!, CUSTOMER"
    })
    void logsInWithTheDemoAccounts(String email, String password, String role) throws Exception {
        login(email, password)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.user.id").isNumber())
                .andExpect(jsonPath("$.user.name").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value(role))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void answersTheSameForAWrongPasswordAndAnUnknownEmail() throws Exception {
        String wrongPassword = login("admin@blossom.demo", "wrong-password")
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn().getResponse().getContentAsString();
        String unknownEmail = login("nobody@blossom.demo", "wrong-password")
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(unknownEmail).isEqualTo(wrongPassword);
    }

    @Test
    void acceptsTheTokenReturnedByLoginOnAProtectedRoute() throws Exception {
        register("Jane", "jane@example.com", PASSWORD).andExpect(status().isCreated());
        String body = login("JANE@example.com", PASSWORD)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");

        // No handler yet for this route: 404 means the request got past the security filters.
        mockMvc.perform(get("/api/orders/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    private ResultActions register(String name, String email, String password) throws Exception {
        return postJson("/api/auth/register", """
                {"name": "%s", "email": "%s", "password": "%s"}
                """.formatted(name, email, password));
    }

    private ResultActions login(String email, String password) throws Exception {
        return postJson("/api/auth/login", """
                {"email": "%s", "password": "%s"}
                """.formatted(email, password));
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
