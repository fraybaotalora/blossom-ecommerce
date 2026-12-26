package com.blossom.ecommerce.product.database;

import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.domain.ProductFilter;
import com.blossom.ecommerce.shared.web.PageQuery;
import com.blossom.ecommerce.shared.web.PageResult;
import java.util.Optional;

public interface ProductDatabaseService {

    /** Products that were withdrawn are not found. */
    Optional<Product> findActiveById(Long id);

    /** The active products that match the filter, ordered by name and then by id. */
    PageResult<Product> search(ProductFilter filter, PageQuery page);

    /**
     * Stores a new product, or the changes to an existing one.
     *
     * @throws org.springframework.dao.OptimisticLockingFailureException if it changed since it was read
     */
    Product save(Product product);
}
