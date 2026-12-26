package com.blossom.ecommerce.identity.service;

import com.blossom.ecommerce.identity.database.UserDatabaseService;
import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.identity.exceptions.InvalidCredentialsException;
import com.blossom.ecommerce.identity.security.PasswordHasher;
import com.blossom.ecommerce.identity.security.TokenIssuer;
import com.blossom.ecommerce.identity.service.command.LoginCommand;
import com.blossom.ecommerce.identity.service.result.LoginResult;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class LoginUserService {

    private final UserDatabaseService userDatabaseService;
    private final PasswordHasher passwordHasher;
    private final TokenIssuer tokenIssuer;
    // Compared when the email is unknown, so that both failures take a similar time.
    private final String unknownUserHash;

    public LoginUserService(UserDatabaseService userDatabaseService, PasswordHasher passwordHasher,
            TokenIssuer tokenIssuer) {
        this.userDatabaseService = userDatabaseService;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
        this.unknownUserHash = passwordHasher.hash(UUID.randomUUID().toString());
    }

    public LoginResult login(LoginCommand command) {
        Optional<User> user = userDatabaseService.findByEmail(User.normalizeEmail(command.email()));
        String hash = user.map(User::getPasswordHash).orElse(unknownUserHash);
        boolean matches = passwordHasher.matches(command.password(), hash);
        if (user.isEmpty() || !matches) {
            throw new InvalidCredentialsException();
        }
        return new LoginResult(user.get(), tokenIssuer.issue(user.get()));
    }
}
