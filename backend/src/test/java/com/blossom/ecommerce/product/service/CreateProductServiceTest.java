package com.blossom.ecommerce.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.domain.ProductType;
import com.blossom.ecommerce.product.service.command.CreateProductCommand;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreateProductServiceTest {

    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";

    @Mock
    private ProductDatabaseService productDatabaseService;

    @InjectMocks
    private CreateProductService createProductService;

    @Test
    void savesAPhysicalProductWithItsStockAndWeight() {
        Product stored = PhysicalProduct.create("Lamp", "Lamp", Category.HOME, BigDecimal.ONE, 3, null);
        when(productDatabaseService.save(any())).thenReturn(stored);

        Product result = createProductService.create(new CreateProductCommand(ProductType.PHYSICAL, "  Lamp  ",
                " Dimmable ", Category.HOME, new BigDecimal("34.5"), 3, new BigDecimal("0.96"), null));

        Product saved = capturedProduct();
        assertThat(saved).isInstanceOf(PhysicalProduct.class);
        assertThat(saved.getName()).isEqualTo("Lamp");
        assertThat(saved.getDescription()).isEqualTo("Dimmable");
        assertThat(saved.getPrice()).isEqualTo(new BigDecimal("34.50"));
        assertThat(((PhysicalProduct) saved).getStock()).isEqualTo(3);
        assertThat(((PhysicalProduct) saved).getWeight()).isEqualTo(new BigDecimal("0.960"));
        assertThat(result).isSameAs(stored);
    }

    @Test
    void savesADigitalProductWithItsDownloadUrl() {
        Product stored = DigitalProduct.create("Guide", "Guide", Category.BOOKS, BigDecimal.TEN, DOWNLOAD_URL);
        when(productDatabaseService.save(any())).thenReturn(stored);

        Product result = createProductService.create(new CreateProductCommand(ProductType.DIGITAL, "Guide", "Guide",
                Category.BOOKS, BigDecimal.TEN, null, null, DOWNLOAD_URL));

        Product saved = capturedProduct();
        assertThat(saved).isInstanceOf(DigitalProduct.class);
        assertThat(((DigitalProduct) saved).getDownloadUrl()).isEqualTo(DOWNLOAD_URL);
        assertThat(result).isSameAs(stored);
    }

    private Product capturedProduct() {
        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productDatabaseService).save(captor.capture());
        return captor.getValue();
    }
}
