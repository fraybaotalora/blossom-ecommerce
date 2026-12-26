package com.blossom.ecommerce.identity.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.identity.domain.Role;
import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.identity.repository.entity.UserEntity;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class UserMapperTest {

    private final UserMapper mapper = Mappers.getMapper(UserMapper.class);

    @Test
    void mapsEntityToDomainUserKeepingEveryField() {
        UserEntity entity = entity(3L, "jane@example.com", "stored-hash", "Jane Doe", Role.ADMIN);

        User user = mapper.toDomain(entity);

        assertThat(user.getId()).isEqualTo(3L);
        assertThat(user.getEmail()).isEqualTo("jane@example.com");
        assertThat(user.getPasswordHash()).isEqualTo("stored-hash");
        assertThat(user.getName()).isEqualTo("Jane Doe");
        assertThat(user.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void mapsDomainUserToEntityKeepingEveryField() {
        User user = new User(4L, "john@example.com", "other-hash", "John Roe", Role.CUSTOMER);

        UserEntity entity = mapper.toEntity(user);

        assertThat(entity.getId()).isEqualTo(4L);
        assertThat(entity.getEmail()).isEqualTo("john@example.com");
        assertThat(entity.getPasswordHash()).isEqualTo("other-hash");
        assertThat(entity.getName()).isEqualTo("John Roe");
        assertThat(entity.getRole()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void mapsANewUserToAnEntityWithoutId() {
        User user = User.register("  New.User@Example.com ", "new-hash", " New User ");

        UserEntity entity = mapper.toEntity(user);

        assertThat(entity.getId()).isNull();
        assertThat(entity.getEmail()).isEqualTo("new.user@example.com");
        assertThat(entity.getPasswordHash()).isEqualTo("new-hash");
        assertThat(entity.getName()).isEqualTo("New User");
        assertThat(entity.getRole()).isEqualTo(Role.CUSTOMER);
    }

    private static UserEntity entity(Long id, String email, String passwordHash, String name, Role role) {
        UserEntity entity = new UserEntity();
        entity.setId(id);
        entity.setEmail(email);
        entity.setPasswordHash(passwordHash);
        entity.setName(name);
        entity.setRole(role);
        return entity;
    }
}
