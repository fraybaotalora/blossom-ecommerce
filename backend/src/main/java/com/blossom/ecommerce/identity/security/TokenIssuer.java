package com.blossom.ecommerce.identity.security;

import com.blossom.ecommerce.identity.domain.IssuedToken;
import com.blossom.ecommerce.identity.domain.User;

public interface TokenIssuer {

    IssuedToken issue(User user);
}
