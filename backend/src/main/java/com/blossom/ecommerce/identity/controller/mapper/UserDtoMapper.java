package com.blossom.ecommerce.identity.controller.mapper;

import com.blossom.ecommerce.identity.controller.dto.LoginRequest;
import com.blossom.ecommerce.identity.controller.dto.LoginResponse;
import com.blossom.ecommerce.identity.controller.dto.RegisterRequest;
import com.blossom.ecommerce.identity.controller.dto.UserResponse;
import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.identity.service.command.LoginCommand;
import com.blossom.ecommerce.identity.service.command.RegisterUserCommand;
import com.blossom.ecommerce.identity.service.result.LoginResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface UserDtoMapper {

    RegisterUserCommand toCommand(RegisterRequest request);

    LoginCommand toCommand(LoginRequest request);

    UserResponse toResponse(User user);

    @Mapping(target = "accessToken", source = "token.accessToken")
    @Mapping(target = "tokenType", constant = "Bearer")
    @Mapping(target = "expiresIn", source = "token.expiresInSeconds")
    LoginResponse toResponse(LoginResult result);
}
