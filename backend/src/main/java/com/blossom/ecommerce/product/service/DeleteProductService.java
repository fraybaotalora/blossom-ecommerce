package com.blossom.ecommerce.product.service;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.exceptions.ProductNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteProductService {

    private final ProductDatabaseService productDatabaseService;

    /** A soft delete: the product is deactivated, not removed. */
    @Transactional
    public void delete(Long id) {
        Product product = productDatabaseService.findActiveById(id).orElseThrow(ProductNotFoundException::new);
        product.deactivate();
        productDatabaseService.save(product);
    }
}
