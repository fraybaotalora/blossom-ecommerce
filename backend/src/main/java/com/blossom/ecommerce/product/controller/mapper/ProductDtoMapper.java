package com.blossom.ecommerce.product.controller.mapper;

import com.blossom.ecommerce.product.controller.dto.ProductRequest;
import com.blossom.ecommerce.product.controller.dto.ProductResponse;
import com.blossom.ecommerce.product.controller.dto.ProductSearchRequest;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.domain.ProductFilter;
import com.blossom.ecommerce.product.service.command.CreateProductCommand;
import com.blossom.ecommerce.product.service.command.UpdateProductCommand;
import com.blossom.ecommerce.shared.web.PageQuery;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ProductDtoMapper {

    CreateProductCommand toCreateCommand(ProductRequest request);

    UpdateProductCommand toUpdateCommand(Long id, ProductRequest request);

    ProductFilter toFilter(ProductSearchRequest request);

    PageQuery toPageQuery(ProductSearchRequest request);

    /** The download URL gives access to what is sold, so it is left out. */
    default ProductResponse toPublicResponse(Product product) {
        return switch (product) {
            case PhysicalProduct physical -> toPhysicalResponse(physical);
            case DigitalProduct digital -> toDigitalResponseWithoutDownloadUrl(digital);
        };
    }

    /** Includes the download URL, so it is only for administrators. */
    default ProductResponse toAdminResponse(Product product) {
        return switch (product) {
            case PhysicalProduct physical -> toPhysicalResponse(physical);
            case DigitalProduct digital -> toDigitalResponse(digital);
        };
    }

    @Mapping(target = "downloadUrl", ignore = true)
    ProductResponse toPhysicalResponse(PhysicalProduct product);

    @Mapping(target = "stock", ignore = true)
    @Mapping(target = "weight", ignore = true)
    ProductResponse toDigitalResponse(DigitalProduct product);

    @Mapping(target = "stock", ignore = true)
    @Mapping(target = "weight", ignore = true)
    @Mapping(target = "downloadUrl", ignore = true)
    ProductResponse toDigitalResponseWithoutDownloadUrl(DigitalProduct product);
}
