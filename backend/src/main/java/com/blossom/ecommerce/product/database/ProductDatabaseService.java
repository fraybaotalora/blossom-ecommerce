package com.blossom.ecommerce.product.database;

import com.blossom.ecommerce.product.domain.Product;
import java.util.Optional;

public interface ProductDatabaseService {

    /** Products that were withdrawn are not found. */
    Optional<Product> findActiveById(Long id);

    /**
     * Stores a new product, or the changes to an existing one.
     *
     * @throws org.springframework.dao.OptimisticLockingFailureException if it changed since it was read
     */
    Product save(Product product);
}
