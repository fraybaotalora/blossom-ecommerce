package com.blossom.ecommerce.order.controller.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.order.controller.dto.CreateOrderRequest;
import com.blossom.ecommerce.order.controller.dto.OrderHistoryRequest;
import com.blossom.ecommerce.order.controller.dto.OrderItemRequest;
import com.blossom.ecommerce.order.controller.dto.OrderItemResponse;
import com.blossom.ecommerce.order.controller.dto.OrderResponse;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.domain.OrderItem;
import com.blossom.ecommerce.order.service.command.CreateOrderCommand;
import com.blossom.ecommerce.order.service.command.OrderItemCommand;
import com.blossom.ecommerce.shared.web.PageQuery;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class OrderDtoMapperTest {

    private static final Instant CREATED_AT = Instant.parse("2026-03-04T05:06:07.123456Z");
    private static final UUID KEY = UUID.fromString("3f2b8c1e-5d4a-4e6f-9a7b-1c2d3e4f5a6b");

    private final OrderDtoMapper mapper = Mappers.getMapper(OrderDtoMapper.class);

    private static OrderItem item(Long id, Long productId, String name, String price, int quantity) {
        return new OrderItem(id, productId, name, new BigDecimal(price), quantity);
    }

    @Test
    void mapsCreateOrderRequestToCommandWithTheUserOfTheToken() {
        CreateOrderRequest request = new CreateOrderRequest(List.of(
                new OrderItemRequest(7L, 2),
                new OrderItemRequest(9L, 1)));

        CreateOrderCommand command = mapper.toCommand(request, 42L, KEY);

        assertThat(command.userId()).isEqualTo(42L);
        assertThat(command.items()).containsExactly(
                new OrderItemCommand(7L, 2),
                new OrderItemCommand(9L, 1));
    }

    @Test
    void mapsIdempotencyKeyOfTheHeaderToTheCommand() {
        CreateOrderRequest request = new CreateOrderRequest(List.of(new OrderItemRequest(7L, 2)));

        CreateOrderCommand command = mapper.toCommand(request, 42L, KEY);

        assertThat(command.idempotencyKey()).isEqualTo(KEY);
        assertThat(command.userId()).isEqualTo(42L);
    }

    @Test
    void mapsOrderHistoryRequestToPageQuery() {
        PageQuery page = mapper.toPageQuery(new OrderHistoryRequest(3, 15));

        assertThat(page.page()).isEqualTo(3);
        assertThat(page.size()).isEqualTo(15);
    }

    @Test
    void mapsOrderToResponseWithItsItemsAndTotal() {
        Order order = new Order(5L, 9L, CREATED_AT, List.of(
                item(11L, 1L, "Desk lamp", "34.50", 2),
                item(12L, 2L, "Guide", "18.00", 1)), null);

        OrderResponse response = mapper.toResponse(order);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.createdAt()).isEqualTo(CREATED_AT);
        assertThat(response.total()).isEqualTo(new BigDecimal("87.00"));
        assertThat(response.items()).hasSize(2);
        assertThat(response.items().get(0).productId()).isEqualTo(1L);
        assertThat(response.items().get(0).productName()).isEqualTo("Desk lamp");
        assertThat(response.items().get(0).unitPrice()).isEqualTo(new BigDecimal("34.50"));
        assertThat(response.items().get(0).quantity()).isEqualTo(2);
        assertThat(response.items().get(0).subtotal()).isEqualTo(new BigDecimal("69.00"));
        assertThat(response.items().get(1).productId()).isEqualTo(2L);
        assertThat(response.items().get(1).productName()).isEqualTo("Guide");
        assertThat(response.items().get(1).unitPrice()).isEqualTo(new BigDecimal("18.00"));
        assertThat(response.items().get(1).quantity()).isEqualTo(1);
        assertThat(response.items().get(1).subtotal()).isEqualTo(new BigDecimal("18.00"));
    }

    @Test
    void mapsOrderItemToResponseWithItsSubtotal() {
        OrderItemResponse response = mapper.toResponse(item(13L, 3L, "Kettle", "24.90", 4));

        assertThat(response.productId()).isEqualTo(3L);
        assertThat(response.productName()).isEqualTo("Kettle");
        assertThat(response.unitPrice()).isEqualTo(new BigDecimal("24.90"));
        assertThat(response.quantity()).isEqualTo(4);
        assertThat(response.subtotal()).isEqualTo(new BigDecimal("99.60"));
    }
}
