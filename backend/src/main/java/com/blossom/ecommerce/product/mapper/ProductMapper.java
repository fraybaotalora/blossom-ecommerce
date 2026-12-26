package com.blossom.ecommerce.product.mapper;

import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.repository.entity.DigitalProductEntity;
import com.blossom.ecommerce.product.repository.entity.PhysicalProductEntity;
import com.blossom.ecommerce.product.repository.entity.ProductEntity;
import org.mapstruct.Mapper;
import org.mapstruct.SubclassExhaustiveStrategy;
import org.mapstruct.SubclassMapping;

/** Keeps the subtype, and the id and version that optimistic locking relies on. */
@Mapper(subclassExhaustiveStrategy = SubclassExhaustiveStrategy.RUNTIME_EXCEPTION)
public interface ProductMapper {

    @SubclassMapping(source = PhysicalProductEntity.class, target = PhysicalProduct.class)
    @SubclassMapping(source = DigitalProductEntity.class, target = DigitalProduct.class)
    Product toDomain(ProductEntity entity);

    @SubclassMapping(source = PhysicalProduct.class, target = PhysicalProductEntity.class)
    @SubclassMapping(source = DigitalProduct.class, target = DigitalProductEntity.class)
    ProductEntity toEntity(Product product);
}
