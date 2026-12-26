package com.blossom.ecommerce.product.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.repository.entity.DigitalProductEntity;
import com.blossom.ecommerce.product.repository.entity.PhysicalProductEntity;
import com.blossom.ecommerce.product.repository.entity.ProductEntity;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ProductMapperTest {

    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";

    private final ProductMapper mapper = Mappers.getMapper(ProductMapper.class);

    @Test
    void mapsAPhysicalProductToItsEntityKeepingEveryField() {
        PhysicalProduct product = new PhysicalProduct(1L, "Lamp", "Dimmable", Category.HOME,
                new BigDecimal("34.50"), false, 3L, 4, new BigDecimal("0.960"));

        ProductEntity entity = mapper.toEntity(product);

        assertThat(entity).isInstanceOf(PhysicalProductEntity.class);
        PhysicalProductEntity physical = (PhysicalProductEntity) entity;
        assertThat(physical.getId()).isEqualTo(1L);
        assertThat(physical.getVersion()).isEqualTo(3L);
        assertThat(physical.isActive()).isFalse();
        assertThat(physical.getName()).isEqualTo("Lamp");
        assertThat(physical.getDescription()).isEqualTo("Dimmable");
        assertThat(physical.getCategory()).isEqualTo(Category.HOME);
        assertThat(physical.getPrice()).isEqualTo(new BigDecimal("34.50"));
        assertThat(physical.getStock()).isEqualTo(4);
        assertThat(physical.getWeight()).isEqualTo(new BigDecimal("0.960"));
    }

    @Test
    void mapsAPhysicalEntityToItsDomainProductKeepingEveryField() {
        PhysicalProductEntity entity = new PhysicalProductEntity();
        entity.setId(2L);
        entity.setVersion(5L);
        entity.setActive(true);
        entity.setName("Mug");
        entity.setDescription("Ceramic");
        entity.setCategory(Category.HOME);
        entity.setPrice(new BigDecimal("9.99"));
        entity.setStock(0);
        entity.setWeight(null);

        Product product = mapper.toDomain(entity);

        assertThat(product).isInstanceOf(PhysicalProduct.class);
        PhysicalProduct physical = (PhysicalProduct) product;
        assertThat(physical.getId()).isEqualTo(2L);
        assertThat(physical.getVersion()).isEqualTo(5L);
        assertThat(physical.isActive()).isTrue();
        assertThat(physical.getName()).isEqualTo("Mug");
        assertThat(physical.getDescription()).isEqualTo("Ceramic");
        assertThat(physical.getCategory()).isEqualTo(Category.HOME);
        assertThat(physical.getPrice()).isEqualTo(new BigDecimal("9.99"));
        assertThat(physical.getStock()).isZero();
        assertThat(physical.getWeight()).isNull();
    }

    @Test
    void mapsADigitalProductToItsEntityKeepingEveryField() {
        DigitalProduct product = new DigitalProduct(3L, "Guide", "E-book", Category.BOOKS,
                new BigDecimal("18.00"), false, 7L, DOWNLOAD_URL);

        ProductEntity entity = mapper.toEntity(product);

        assertThat(entity).isInstanceOf(DigitalProductEntity.class);
        DigitalProductEntity digital = (DigitalProductEntity) entity;
        assertThat(digital.getId()).isEqualTo(3L);
        assertThat(digital.getVersion()).isEqualTo(7L);
        assertThat(digital.isActive()).isFalse();
        assertThat(digital.getName()).isEqualTo("Guide");
        assertThat(digital.getDescription()).isEqualTo("E-book");
        assertThat(digital.getCategory()).isEqualTo(Category.BOOKS);
        assertThat(digital.getPrice()).isEqualTo(new BigDecimal("18.00"));
        assertThat(digital.getDownloadUrl()).isEqualTo(DOWNLOAD_URL);
    }

    @Test
    void mapsADigitalEntityToItsDomainProductKeepingEveryField() {
        DigitalProductEntity entity = new DigitalProductEntity();
        entity.setId(4L);
        entity.setVersion(0L);
        entity.setActive(true);
        entity.setName("Editor");
        entity.setDescription("Desktop");
        entity.setCategory(Category.SOFTWARE);
        entity.setPrice(new BigDecimal("59.00"));
        entity.setDownloadUrl(DOWNLOAD_URL);

        Product product = mapper.toDomain(entity);

        assertThat(product).isInstanceOf(DigitalProduct.class);
        DigitalProduct digital = (DigitalProduct) product;
        assertThat(digital.getId()).isEqualTo(4L);
        assertThat(digital.getVersion()).isZero();
        assertThat(digital.isActive()).isTrue();
        assertThat(digital.getName()).isEqualTo("Editor");
        assertThat(digital.getDescription()).isEqualTo("Desktop");
        assertThat(digital.getCategory()).isEqualTo(Category.SOFTWARE);
        assertThat(digital.getPrice()).isEqualTo(new BigDecimal("59.00"));
        assertThat(digital.getDownloadUrl()).isEqualTo(DOWNLOAD_URL);
    }
}
