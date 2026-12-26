package com.blossom.ecommerce.product.repository;

import com.blossom.ecommerce.product.repository.entity.ProductEntity;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository
        extends JpaRepository<ProductEntity, Long>, JpaSpecificationExecutor<ProductEntity> {

    Optional<ProductEntity> findByIdAndActiveTrue(Long id);

    // One query, so the rows are locked in the order it returns them.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProductEntity p where p.id in :ids and p.active = true order by p.id")
    List<ProductEntity> findActiveByIdForUpdate(@Param("ids") Collection<Long> ids);
}
