package com.blossom.ecommerce.order.database;

import com.blossom.ecommerce.identity.repository.entity.UserEntity;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.exceptions.IdempotencyKeyReusedException;
import com.blossom.ecommerce.order.mapper.OrderMapper;
import com.blossom.ecommerce.order.repository.OrderRepository;
import com.blossom.ecommerce.order.repository.entity.OrderEntity;
import com.blossom.ecommerce.product.repository.entity.ProductEntity;
import com.blossom.ecommerce.shared.web.PageQuery;
import com.blossom.ecommerce.shared.web.PageResult;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class OrderDatabaseServiceImpl implements OrderDatabaseService {

    private static final String UNIQUE_KEY_CONSTRAINT = "uq_orders_user_idempotency_key";

    // The id breaks ties between orders of the same instant.
    private static final Sort HISTORY_ORDER = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final OrderRepository orders;
    private final OrderMapper mapper;
    private final EntityManager entityManager;

    @Override
    public Order save(Order order) {
        OrderEntity entity = mapper.toEntity(order);
        // References only carry the id, so no user or product is loaded to link them.
        entity.setUser(entityManager.getReference(UserEntity.class, order.getUserId()));
        for (int i = 0; i < order.getItems().size(); i++) {
            entity.getItems().get(i).setProduct(
                    entityManager.getReference(ProductEntity.class, order.getItems().get(i).getProductId()));
        }
        try {
            // Flushed here so that a constraint violation surfaces inside this method.
            return mapper.toDomain(orders.saveAndFlush(entity));
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException violation
                    && UNIQUE_KEY_CONSTRAINT.equals(violation.getConstraintName())) {
                throw new IdempotencyKeyReusedException();
            }
            throw ex;
        }
    }

    @Override
    public Optional<Order> findByUserIdAndIdempotencyKey(Long userId, UUID idempotencyKey) {
        return orders.findByUserIdAndIdempotencyKey(userId, idempotencyKey).map(mapper::toDomain);
    }

    @Override
    public PageResult<Order> findByUserId(Long userId, PageQuery page) {
        Page<OrderEntity> found = orders.findByUserId(userId,
                PageRequest.of(page.page(), page.size(), HISTORY_ORDER));
        // The items of the whole page are loaded together, see default_batch_fetch_size.
        List<Order> content = found.map(mapper::toDomain).getContent();
        return new PageResult<>(content, page.page(), page.size(), found.getTotalElements());
    }
}
