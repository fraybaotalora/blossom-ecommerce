package com.blossom.ecommerce.product.service;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.exceptions.ProductNotFoundException;
import com.blossom.ecommerce.product.service.command.UpdateProductCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateProductService {

    private final ProductDatabaseService productDatabaseService;

    @Transactional
    public Product update(UpdateProductCommand command) {
        Product product = productDatabaseService.findActiveById(command.id())
                .orElseThrow(ProductNotFoundException::new);
        product.requireType(command.type());
        switch (product) {
            case PhysicalProduct physical -> physical.change(command.name(), command.description(),
                    command.category(), command.price(), command.stock(), command.weight());
            case DigitalProduct digital -> digital.change(command.name(), command.description(),
                    command.category(), command.price(), command.downloadUrl());
        }
        return productDatabaseService.save(product);
    }
}
