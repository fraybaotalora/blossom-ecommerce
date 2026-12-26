package com.blossom.ecommerce.identity.service.result;

import com.blossom.ecommerce.identity.domain.IssuedToken;
import com.blossom.ecommerce.identity.domain.User;

public record LoginResult(User user, IssuedToken token) {
}
