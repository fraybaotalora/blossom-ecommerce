package com.blossom.ecommerce.order.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.identity.repository.entity.UserEntity;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.domain.OrderItem;
import com.blossom.ecommerce.order.repository.entity.OrderEntity;
import com.blossom.ecommerce.order.repository.entity.OrderItemEntity;
import com.blossom.ecommerce.product.repository.entity.PhysicalProductEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;

class OrderMapperTest {

    private static final Instant CREATED_AT = Instant.parse("2026-03-04T05:06:07.123456Z");
    private static final UUID KEY = UUID.fromString("3f2b8c1e-5d4a-4e6f-9a7b-1c2d3e4f5a6b");

    static Stream<UUID> idempotencyKeysWithAndWithoutValue() {
        return Stream.of(KEY, null);
    }

    private final OrderMapper mapper = Mappers.getMapper(OrderMapper.class);

    private static OrderItem item(Long id, Long productId, String name, String price, int quantity) {
        return new OrderItem(id, productId, name, new BigDecimal(price), quantity);
    }

    private static OrderItemEntity itemEntity(Long id, Long productId, String name, String price, int quantity) {
        PhysicalProductEntity product = new PhysicalProductEntity();
        product.setId(productId);
        OrderItemEntity entity = new OrderItemEntity();
        entity.setId(id);
        entity.setProduct(product);
        entity.setProductName(name);
        entity.setUnitPrice(new BigDecimal(price));
        entity.setQuantity(quantity);
        return entity;
    }

    @Test
    void mapsDomainOrderToEntityKeepingEveryFieldAndLinkingItsItemsToIt() {
        Order order = new Order(5L, 9L, CREATED_AT, List.of(
                item(11L, 1L, "Desk lamp", "34.50", 2),
                item(12L, 2L, "Guide", "18.00", 1)), null);

        OrderEntity entity = mapper.toEntity(order);

        assertThat(entity.getId()).isEqualTo(5L);
        assertThat(entity.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(entity.getUser()).isNull();
        assertThat(entity.getItems()).hasSize(2);
        OrderItemEntity first = entity.getItems().get(0);
        assertThat(first.getId()).isEqualTo(11L);
        assertThat(first.getProductName()).isEqualTo("Desk lamp");
        assertThat(first.getUnitPrice()).isEqualTo(new BigDecimal("34.50"));
        assertThat(first.getQuantity()).isEqualTo(2);
        assertThat(first.getOrder()).isSameAs(entity);
        OrderItemEntity second = entity.getItems().get(1);
        assertThat(second.getId()).isEqualTo(12L);
        assertThat(second.getProductName()).isEqualTo("Guide");
        assertThat(second.getUnitPrice()).isEqualTo(new BigDecimal("18.00"));
        assertThat(second.getQuantity()).isEqualTo(1);
        assertThat(second.getOrder()).isSameAs(entity);
    }

    @Test
    void mapsDomainItemToEntityLeavingItsOrderAndProductUnset() {
        OrderItem item = item(13L, 3L, "Kettle", "24.90", 4);

        OrderItemEntity entity = mapper.toEntity(item);

        assertThat(entity.getId()).isEqualTo(13L);
        assertThat(entity.getProductName()).isEqualTo("Kettle");
        assertThat(entity.getUnitPrice()).isEqualTo(new BigDecimal("24.90"));
        assertThat(entity.getQuantity()).isEqualTo(4);
        assertThat(entity.getOrder()).isNull();
        assertThat(entity.getProduct()).isNull();
    }

    @Test
    void mapsOrderEntityToDomainOrderWithTheIdOfItsUser() {
        UserEntity user = new UserEntity();
        user.setId(9L);
        OrderEntity entity = new OrderEntity();
        entity.setId(5L);
        entity.setUser(user);
        entity.setCreatedAt(CREATED_AT);
        entity.getItems().add(itemEntity(11L, 1L, "Desk lamp", "34.50", 2));
        entity.getItems().add(itemEntity(12L, 2L, "Guide", "18.00", 1));

        Order order = mapper.toDomain(entity);

        assertThat(order.getId()).isEqualTo(5L);
        assertThat(order.getUserId()).isEqualTo(9L);
        assertThat(order.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(order.getItems()).hasSize(2);
        assertThat(order.getItems().get(0).getId()).isEqualTo(11L);
        assertThat(order.getItems().get(0).getProductId()).isEqualTo(1L);
        assertThat(order.getItems().get(0).getProductName()).isEqualTo("Desk lamp");
        assertThat(order.getItems().get(0).getUnitPrice()).isEqualTo(new BigDecimal("34.50"));
        assertThat(order.getItems().get(0).getQuantity()).isEqualTo(2);
        assertThat(order.getItems().get(1).getId()).isEqualTo(12L);
        assertThat(order.getItems().get(1).getProductId()).isEqualTo(2L);
        assertThat(order.getItems().get(1).getProductName()).isEqualTo("Guide");
        assertThat(order.getItems().get(1).getUnitPrice()).isEqualTo(new BigDecimal("18.00"));
        assertThat(order.getItems().get(1).getQuantity()).isEqualTo(1);
    }

    @Test
    void mapsOrderItemEntityToDomainItemWithTheIdOfItsProduct() {
        OrderItemEntity entity = itemEntity(14L, 6L, "T-shirt", "19.95", 3);

        OrderItem item = mapper.toDomain(entity);

        assertThat(item.getId()).isEqualTo(14L);
        assertThat(item.getProductId()).isEqualTo(6L);
        assertThat(item.getProductName()).isEqualTo("T-shirt");
        assertThat(item.getUnitPrice()).isEqualTo(new BigDecimal("19.95"));
        assertThat(item.getQuantity()).isEqualTo(3);
    }

    @ParameterizedTest
    @MethodSource("idempotencyKeysWithAndWithoutValue")
    void mapsDomainOrderToEntityKeepingItsIdempotencyKey(UUID key) {
        Order order = new Order(5L, 9L, CREATED_AT, List.of(item(11L, 1L, "Desk lamp", "34.50", 2)), key);

        OrderEntity entity = mapper.toEntity(order);

        assertThat(entity.getIdempotencyKey()).isEqualTo(key);
    }

    @ParameterizedTest
    @MethodSource("idempotencyKeysWithAndWithoutValue")
    void mapsOrderEntityToDomainOrderKeepingItsIdempotencyKey(UUID key) {
        UserEntity user = new UserEntity();
        user.setId(9L);
        OrderEntity entity = new OrderEntity();
        entity.setId(5L);
        entity.setUser(user);
        entity.setCreatedAt(CREATED_AT);
        entity.setIdempotencyKey(key);

        Order order = mapper.toDomain(entity);

        assertThat(order.getIdempotencyKey()).isEqualTo(key);
    }
}
