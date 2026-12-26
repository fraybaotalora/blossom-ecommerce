package com.blossom.ecommerce.product.database;

import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.domain.ProductFilter;
import com.blossom.ecommerce.product.mapper.ProductMapper;
import com.blossom.ecommerce.product.repository.ProductRepository;
import com.blossom.ecommerce.product.repository.ProductSpecifications;
import com.blossom.ecommerce.product.repository.entity.ProductEntity;
import com.blossom.ecommerce.shared.web.PageQuery;
import com.blossom.ecommerce.shared.web.PageResult;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class ProductDatabaseServiceImpl implements ProductDatabaseService {

    // The id breaks ties between equal names, so no product is repeated or lost between pages.
    private static final Sort SEARCH_ORDER = Sort.by("name", "id");

    private final ProductRepository products;
    private final ProductMapper mapper;

    @Override
    public Optional<Product> findActiveById(Long id) {
        return products.findByIdAndActiveTrue(id).map(mapper::toDomain);
    }

    @Override
    public List<Product> lockActiveByIds(Collection<Long> ids) {
        return products.findActiveByIdForUpdate(ids).stream().map(mapper::toDomain).toList();
    }

    @Override
    public PageResult<Product> search(ProductFilter filter, PageQuery page) {
        Page<ProductEntity> found = products.findAll(ProductSpecifications.matching(filter),
                PageRequest.of(page.page(), page.size(), SEARCH_ORDER));
        List<Product> content = found.map(mapper::toDomain).getContent();
        return new PageResult<>(content, page.page(), page.size(), found.getTotalElements());
    }

    @Override
    public Product save(Product product) {
        // Flushed here so that the returned product already carries its new version.
        return mapper.toDomain(products.saveAndFlush(mapper.toEntity(product)));
    }
}
