package com.blossom.ecommerce.product.controller.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.product.controller.dto.ProductRequest;
import com.blossom.ecommerce.product.controller.dto.ProductResponse;
import com.blossom.ecommerce.product.controller.dto.ProductSearchRequest;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.ProductFilter;
import com.blossom.ecommerce.product.domain.ProductType;
import com.blossom.ecommerce.product.service.command.CreateProductCommand;
import com.blossom.ecommerce.product.service.command.UpdateProductCommand;
import com.blossom.ecommerce.shared.web.PageQuery;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ProductDtoMapperTest {

    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";

    private final ProductDtoMapper mapper = Mappers.getMapper(ProductDtoMapper.class);

    @Test
    void mapsDigitalRequestToCreateCommandKeepingEveryField() {
        ProductRequest request = new ProductRequest(ProductType.DIGITAL, "Guide", "E-book", Category.BOOKS,
                new BigDecimal("18.00"), null, null, DOWNLOAD_URL);

        CreateProductCommand command = mapper.toCreateCommand(request);

        assertThat(command.type()).isEqualTo(ProductType.DIGITAL);
        assertThat(command.name()).isEqualTo("Guide");
        assertThat(command.description()).isEqualTo("E-book");
        assertThat(command.category()).isEqualTo(Category.BOOKS);
        assertThat(command.price()).isEqualTo(new BigDecimal("18.00"));
        assertThat(command.stock()).isNull();
        assertThat(command.weight()).isNull();
        assertThat(command.downloadUrl()).isEqualTo(DOWNLOAD_URL);
    }

    @Test
    void mapsIdAndPhysicalRequestToUpdateCommandKeepingEveryField() {
        ProductRequest request = new ProductRequest(ProductType.PHYSICAL, "Lamp", "Dimmable", Category.HOME,
                new BigDecimal("34.50"), 4, new BigDecimal("0.960"), null);

        UpdateProductCommand command = mapper.toUpdateCommand(12L, request);

        assertThat(command.id()).isEqualTo(12L);
        assertThat(command.type()).isEqualTo(ProductType.PHYSICAL);
        assertThat(command.name()).isEqualTo("Lamp");
        assertThat(command.description()).isEqualTo("Dimmable");
        assertThat(command.category()).isEqualTo(Category.HOME);
        assertThat(command.price()).isEqualTo(new BigDecimal("34.50"));
        assertThat(command.stock()).isEqualTo(4);
        assertThat(command.weight()).isEqualTo(new BigDecimal("0.960"));
        assertThat(command.downloadUrl()).isNull();
    }

    @Test
    void mapsPhysicalProductToAdminResponseWithoutDownloadUrl() {
        PhysicalProduct product = new PhysicalProduct(5L, "Lamp", "Dimmable", Category.HOME,
                new BigDecimal("34.50"), true, 2L, 4, new BigDecimal("0.960"));

        ProductResponse response = mapper.toAdminResponse(product);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.type()).isEqualTo(ProductType.PHYSICAL);
        assertThat(response.name()).isEqualTo("Lamp");
        assertThat(response.description()).isEqualTo("Dimmable");
        assertThat(response.category()).isEqualTo(Category.HOME);
        assertThat(response.price()).isEqualTo(new BigDecimal("34.50"));
        assertThat(response.stock()).isEqualTo(4);
        assertThat(response.weight()).isEqualTo(new BigDecimal("0.960"));
        assertThat(response.downloadUrl()).isNull();
    }

    @Test
    void mapsPhysicalProductToPublicResponseKeepingEveryField() {
        PhysicalProduct product = new PhysicalProduct(5L, "Lamp", "Dimmable", Category.HOME,
                new BigDecimal("34.50"), true, 2L, 4, new BigDecimal("0.960"));

        ProductResponse response = mapper.toPublicResponse(product);

        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.type()).isEqualTo(ProductType.PHYSICAL);
        assertThat(response.name()).isEqualTo("Lamp");
        assertThat(response.description()).isEqualTo("Dimmable");
        assertThat(response.category()).isEqualTo(Category.HOME);
        assertThat(response.price()).isEqualTo(new BigDecimal("34.50"));
        assertThat(response.stock()).isEqualTo(4);
        assertThat(response.weight()).isEqualTo(new BigDecimal("0.960"));
        assertThat(response.downloadUrl()).isNull();
    }

    @Test
    void mapsDigitalProductToAdminResponseWithDownloadUrl() {
        DigitalProduct product = new DigitalProduct(6L, "Guide", "E-book", Category.BOOKS,
                new BigDecimal("18.00"), true, 1L, DOWNLOAD_URL);

        ProductResponse response = mapper.toAdminResponse(product);

        assertThat(response.id()).isEqualTo(6L);
        assertThat(response.type()).isEqualTo(ProductType.DIGITAL);
        assertThat(response.name()).isEqualTo("Guide");
        assertThat(response.price()).isEqualTo(new BigDecimal("18.00"));
        assertThat(response.stock()).isNull();
        assertThat(response.weight()).isNull();
        assertThat(response.downloadUrl()).isEqualTo(DOWNLOAD_URL);
    }

    @Test
    void mapsDigitalProductToPublicResponseWithoutDownloadUrl() {
        DigitalProduct product = new DigitalProduct(6L, "Guide", "E-book", Category.BOOKS,
                new BigDecimal("18.00"), true, 1L, DOWNLOAD_URL);

        ProductResponse response = mapper.toPublicResponse(product);

        assertThat(response.id()).isEqualTo(6L);
        assertThat(response.name()).isEqualTo("Guide");
        assertThat(response.stock()).isNull();
        assertThat(response.weight()).isNull();
        assertThat(response.downloadUrl()).isNull();
    }

    @Test
    void mapsSearchRequestToFilterKeepingEveryField() {
        ProductSearchRequest request = new ProductSearchRequest("Lamp", Category.HOME, new BigDecimal("10.00"),
                new BigDecimal("99.99"), 3, 7);

        ProductFilter filter = mapper.toFilter(request);

        assertThat(filter.name()).isEqualTo("Lamp");
        assertThat(filter.category()).isEqualTo(Category.HOME);
        assertThat(filter.minPrice()).isEqualTo(new BigDecimal("10.00"));
        assertThat(filter.maxPrice()).isEqualTo(new BigDecimal("99.99"));
    }

    @Test
    void mapsSearchRequestToPageQueryKeepingPageAndSize() {
        ProductSearchRequest request = new ProductSearchRequest("Lamp", Category.HOME, new BigDecimal("10.00"),
                new BigDecimal("99.99"), 3, 7);

        PageQuery page = mapper.toPageQuery(request);

        assertThat(page.page()).isEqualTo(3);
        assertThat(page.size()).isEqualTo(7);
    }
}
