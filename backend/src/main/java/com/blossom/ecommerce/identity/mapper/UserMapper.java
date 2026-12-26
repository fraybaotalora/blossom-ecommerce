package com.blossom.ecommerce.identity.mapper;

import com.blossom.ecommerce.identity.domain.User;
import com.blossom.ecommerce.identity.repository.entity.UserEntity;
import org.mapstruct.Mapper;

@Mapper
public interface UserMapper {

    User toDomain(UserEntity entity);

    UserEntity toEntity(User user);
}
