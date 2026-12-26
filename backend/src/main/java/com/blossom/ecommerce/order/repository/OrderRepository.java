package com.blossom.ecommerce.order.repository;

import com.blossom.ecommerce.order.repository.entity.OrderEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    Page<OrderEntity> findByUserId(Long userId, Pageable pageable);

    Optional<OrderEntity> findByUserIdAndIdempotencyKey(Long userId, UUID idempotencyKey);
}
