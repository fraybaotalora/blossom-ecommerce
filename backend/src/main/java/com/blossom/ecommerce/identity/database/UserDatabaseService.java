package com.blossom.ecommerce.identity.database;

import com.blossom.ecommerce.identity.domain.User;
import java.util.Optional;

/** Emails passed to these methods must already be normalized. */
public interface UserDatabaseService {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /**
     * @throws com.blossom.ecommerce.identity.exceptions.EmailAlreadyRegisteredException if the email is already taken
     */
    User save(User user);
}
