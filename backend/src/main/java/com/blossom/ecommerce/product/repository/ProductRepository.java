package com.blossom.ecommerce.product.repository;

import com.blossom.ecommerce.product.repository.entity.ProductEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {

    Optional<ProductEntity> findByIdAndActiveTrue(Long id);
}
