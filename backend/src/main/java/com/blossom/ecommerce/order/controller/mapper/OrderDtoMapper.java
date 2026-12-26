package com.blossom.ecommerce.order.controller.mapper;

import com.blossom.ecommerce.order.controller.dto.CreateOrderRequest;
import com.blossom.ecommerce.order.controller.dto.OrderHistoryRequest;
import com.blossom.ecommerce.order.controller.dto.OrderItemResponse;
import com.blossom.ecommerce.order.controller.dto.OrderResponse;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.domain.OrderItem;
import com.blossom.ecommerce.order.service.command.CreateOrderCommand;
import com.blossom.ecommerce.shared.web.PageQuery;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface OrderDtoMapper {

    CreateOrderCommand toCommand(CreateOrderRequest request, Long userId, UUID idempotencyKey);

    PageQuery toPageQuery(OrderHistoryRequest request);

    @Mapping(target = "total", expression = "java(order.total())")
    OrderResponse toResponse(Order order);

    @Mapping(target = "subtotal", expression = "java(item.subtotal())")
    OrderItemResponse toResponse(OrderItem item);
}
