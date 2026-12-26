package com.blossom.ecommerce.identity.database;

import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.identity.exceptions.EmailAlreadyRegisteredException;
import com.blossom.ecommerce.identity.mapper.UserMapper;
import com.blossom.ecommerce.identity.repository.UserRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class UserDatabaseServiceImpl implements UserDatabaseService {

    private static final String UNIQUE_EMAIL_CONSTRAINT = "uq_users_email";

    private final UserRepository users;
    private final UserMapper mapper;

    @Override
    public Optional<User> findByEmail(String email) {
        return users.findByEmail(email).map(mapper::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return users.existsByEmail(email);
    }

    @Override
    public User save(User user) {
        try {
            // Flushed here so that a constraint violation surfaces inside this method.
            return mapper.toDomain(users.saveAndFlush(mapper.toEntity(user)));
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException violation
                    && UNIQUE_EMAIL_CONSTRAINT.equals(violation.getConstraintName())) {
                throw new EmailAlreadyRegisteredException();
            }
            throw ex;
        }
    }
}
