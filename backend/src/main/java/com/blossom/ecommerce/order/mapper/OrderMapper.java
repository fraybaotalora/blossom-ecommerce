package com.blossom.ecommerce.order.mapper;

import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.domain.OrderItem;
import com.blossom.ecommerce.order.repository.entity.OrderEntity;
import com.blossom.ecommerce.order.repository.entity.OrderItemEntity;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/** The user and the products are only known by id in the domain, so linking them is left to the caller. */
@Mapper
public interface OrderMapper {

    @Mapping(target = "userId", source = "user.id")
    Order toDomain(OrderEntity entity);

    @Mapping(target = "productId", source = "product.id")
    OrderItem toDomain(OrderItemEntity entity);

    @Mapping(target = "user", ignore = true)
    OrderEntity toEntity(Order order);

    @Mapping(target = "order", ignore = true)
    @Mapping(target = "product", ignore = true)
    OrderItemEntity toEntity(OrderItem item);

    @AfterMapping
    default void linkItems(@MappingTarget OrderEntity order) {
        order.getItems().forEach(item -> item.setOrder(order));
    }
}
