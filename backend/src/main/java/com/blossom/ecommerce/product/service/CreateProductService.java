package com.blossom.ecommerce.product.service;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.service.command.CreateProductCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CreateProductService {

    private final ProductDatabaseService productDatabaseService;

    public Product create(CreateProductCommand command) {
        Product product = switch (command.type()) {
            case PHYSICAL -> PhysicalProduct.create(command.name(), command.description(), command.category(),
                    command.price(), command.stock(), command.weight());
            case DIGITAL -> DigitalProduct.create(command.name(), command.description(), command.category(),
                    command.price(), command.downloadUrl());
        };
        return productDatabaseService.save(product);
    }
}
