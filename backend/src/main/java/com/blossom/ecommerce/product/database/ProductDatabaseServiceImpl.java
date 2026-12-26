package com.blossom.ecommerce.product.database;

import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.mapper.ProductMapper;
import com.blossom.ecommerce.product.repository.ProductRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class ProductDatabaseServiceImpl implements ProductDatabaseService {

    private final ProductRepository products;
    private final ProductMapper mapper;

    @Override
    public Optional<Product> findActiveById(Long id) {
        return products.findByIdAndActiveTrue(id).map(mapper::toDomain);
    }

    @Override
    public Product save(Product product) {
        // Flushed here so that the returned product already carries its new version.
        return mapper.toDomain(products.saveAndFlush(mapper.toEntity(product)));
    }
}
