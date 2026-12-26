package com.blossom.ecommerce.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Locale;
import org.junit.jupiter.api.Test;

class UserTest {

    @Test
    void registrationCreatesACustomerWithNormalizedData() {
        User user = User.register("  Jane.Doe@Example.COM ", "hash", "  Jane Doe ");

        assertThat(user.getId()).isNull();
        assertThat(user.getEmail()).isEqualTo("jane.doe@example.com");
        assertThat(user.getName()).isEqualTo("Jane Doe");
        assertThat(user.getPasswordHash()).isEqualTo("hash");
        assertThat(user.getRole()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void normalizationDoesNotDependOnTheSystemLocale() {
        Locale original = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr"));
        try {
            assertThat(User.normalizeEmail("ADMIN@EXAMPLE.COM")).isEqualTo("admin@example.com");
        } finally {
            Locale.setDefault(original);
        }
    }
}
