package com.blossom.ecommerce.identity.service;

import com.blossom.ecommerce.identity.database.UserDatabaseService;
import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.identity.exceptions.EmailAlreadyRegisteredException;
import com.blossom.ecommerce.identity.security.PasswordHasher;
import com.blossom.ecommerce.identity.service.command.RegisterUserCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Not transactional, so no database connection is held while the password is hashed. The unique
 * constraint covers two registrations that pass the check at the same time.
 */
@Service
@RequiredArgsConstructor
public class RegisterUserService {

    private final UserDatabaseService userDatabaseService;
    private final PasswordHasher passwordHasher;

    public User register(RegisterUserCommand command) {
        String email = User.normalizeEmail(command.email());
        if (userDatabaseService.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        String passwordHash = passwordHasher.hash(command.password());
        return userDatabaseService.save(User.register(email, passwordHash, command.name()));
    }
}
