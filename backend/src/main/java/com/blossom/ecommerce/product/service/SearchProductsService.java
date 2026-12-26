package com.blossom.ecommerce.product.service;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.domain.ProductFilter;
import com.blossom.ecommerce.shared.web.PageQuery;
import com.blossom.ecommerce.shared.web.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SearchProductsService {

    private final ProductDatabaseService productDatabaseService;

    public PageResult<Product> search(ProductFilter filter, PageQuery page) {
        return productDatabaseService.search(filter, page);
    }
}
