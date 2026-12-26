package com.blossom.ecommerce.order.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecommerce.identity.repository.entity.UserEntity;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.domain.OrderItem;
import com.blossom.ecommerce.order.exceptions.IdempotencyKeyReusedException;
import com.blossom.ecommerce.order.mapper.OrderMapper;
import com.blossom.ecommerce.order.repository.OrderRepository;
import com.blossom.ecommerce.order.repository.entity.OrderEntity;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class OrderDatabaseServiceImplTest {

    private static final Long USER_ID = 9L;
    private static final UUID KEY = UUID.fromString("3f2b8c1e-5d4a-4e6f-9a7b-1c2d3e4f5a6b");
    private static final String IDEMPOTENCY_CONSTRAINT = "uq_orders_user_idempotency_key";
    private static final String REUSED_MESSAGE =
            "The Idempotency-Key was already used for an order with different products or quantities";

    @Mock
    private OrderRepository orders;

    @Mock
    private EntityManager entityManager;

    private final OrderMapper mapper = Mappers.getMapper(OrderMapper.class);

    private OrderDatabaseServiceImpl service() {
        return new OrderDatabaseServiceImpl(orders, mapper, entityManager);
    }

    private static Order orderWithKey(UUID key) {
        return new Order(null, USER_ID, Instant.parse("2026-03-04T05:06:07.123456Z"),
                List.of(new OrderItem(null, 1L, "Desk lamp", new BigDecimal("34.50"), 2)), key);
    }

    private static DataIntegrityViolationException violation(String constraint) {
        return new DataIntegrityViolationException("constraint failed",
                new ConstraintViolationException("constraint failed", new SQLException(), constraint));
    }

    @Test
    void savesTheOrderWithItsIdempotencyKey() {
        when(orders.saveAndFlush(any())).thenAnswer(invocation -> invocation.getArgument(0));

        service().save(orderWithKey(KEY));

        ArgumentCaptor<OrderEntity> captor = ArgumentCaptor.forClass(OrderEntity.class);
        verify(orders).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getIdempotencyKey()).isEqualTo(KEY);
    }

    @Test
    void violationOfTheIdempotencyKeyConstraintBecomesIdempotencyKeyReused() {
        when(orders.saveAndFlush(any())).thenThrow(violation(IDEMPOTENCY_CONSTRAINT));
        Order order = orderWithKey(KEY);

        assertThatThrownBy(() -> service().save(order))
                .isInstanceOf(IdempotencyKeyReusedException.class)
                .hasMessage(REUSED_MESSAGE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"uq_users_email", "fk_orders_user_id", "uq_orders_user_idempotency_key_other"})
    void violationOfAnotherConstraintIsRethrownAsTheSameInstance(String constraint) {
        DataIntegrityViolationException failure = violation(constraint);
        when(orders.saveAndFlush(any())).thenThrow(failure);
        Order order = orderWithKey(KEY);

        assertThatThrownBy(() -> service().save(order)).isSameAs(failure);
    }

    @Test
    void dataIntegrityViolationWithAnotherCauseIsRethrownAsTheSameInstance() {
        DataIntegrityViolationException failure = new DataIntegrityViolationException("not a constraint",
                new IllegalStateException("another cause"));
        when(orders.saveAndFlush(any())).thenThrow(failure);
        Order order = orderWithKey(KEY);

        assertThatThrownBy(() -> service().save(order)).isSameAs(failure);
    }

    @Test
    void looksTheKeyUpWithinTheUserOfTheOrder() {
        UserEntity user = new UserEntity();
        user.setId(USER_ID);
        OrderEntity entity = new OrderEntity();
        entity.setId(7L);
        entity.setUser(user);
        entity.setCreatedAt(Instant.parse("2026-03-04T05:06:07.123456Z"));
        entity.setIdempotencyKey(KEY);
        when(orders.findByUserIdAndIdempotencyKey(USER_ID, KEY)).thenReturn(Optional.of(entity));

        Optional<Order> found = service().findByUserIdAndIdempotencyKey(USER_ID, KEY);

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(7L);
        assertThat(found.get().getUserId()).isEqualTo(USER_ID);
        assertThat(found.get().getIdempotencyKey()).isEqualTo(KEY);
        verify(orders).findByUserIdAndIdempotencyKey(USER_ID, KEY);
    }
}
