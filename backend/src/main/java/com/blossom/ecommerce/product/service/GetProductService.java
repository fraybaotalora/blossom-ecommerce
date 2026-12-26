package com.blossom.ecommerce.product.service;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.exceptions.ProductNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GetProductService {

    private final ProductDatabaseService productDatabaseService;

    public Product get(Long id) {
        return productDatabaseService.findActiveById(id).orElseThrow(ProductNotFoundException::new);
    }
}
