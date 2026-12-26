package com.blossom.ecommerce.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.domain.ProductType;
import com.blossom.ecommerce.product.exceptions.ProductNotFoundException;
import com.blossom.ecommerce.product.exceptions.ProductTypeChangeException;
import com.blossom.ecommerce.product.service.command.UpdateProductCommand;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateProductServiceTest {

    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";

    @Mock
    private ProductDatabaseService productDatabaseService;

    @InjectMocks
    private UpdateProductService updateProductService;

    @Test
    void changesAndSavesAPhysicalProduct() {
        PhysicalProduct existing = new PhysicalProduct(7L, "Old", "Old", Category.BOOKS, BigDecimal.ONE, true, 2L,
                1, null);
        when(productDatabaseService.findActiveById(7L)).thenReturn(Optional.of(existing));
        when(productDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Product result = updateProductService.update(new UpdateProductCommand(7L, ProductType.PHYSICAL, "New",
                "New", Category.HOME, new BigDecimal("20"), 9, new BigDecimal("0.5"), null));

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productDatabaseService).save(captor.capture());
        assertThat(captor.getValue()).isSameAs(existing);
        assertThat(result).isSameAs(existing);
        assertThat(existing.getName()).isEqualTo("New");
        assertThat(existing.getCategory()).isEqualTo(Category.HOME);
        assertThat(existing.getPrice()).isEqualTo(new BigDecimal("20.00"));
        assertThat(existing.getStock()).isEqualTo(9);
        assertThat(existing.getWeight()).isEqualTo(new BigDecimal("0.500"));
        assertThat(existing.getId()).isEqualTo(7L);
        assertThat(existing.getVersion()).isEqualTo(2L);
    }

    @Test
    void changesAndSavesADigitalProduct() {
        DigitalProduct existing = new DigitalProduct(8L, "Old", "Old", Category.BOOKS, BigDecimal.ONE, true, 3L,
                "https://downloads.example.com/old.epub");
        when(productDatabaseService.findActiveById(8L)).thenReturn(Optional.of(existing));
        when(productDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        updateProductService.update(new UpdateProductCommand(8L, ProductType.DIGITAL, "New", "New",
                Category.BOOKS, BigDecimal.TEN, null, null, DOWNLOAD_URL));

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productDatabaseService).save(captor.capture());
        assertThat(captor.getValue()).isSameAs(existing);
        assertThat(existing.getName()).isEqualTo("New");
        assertThat(existing.getPrice()).isEqualTo(new BigDecimal("10.00"));
        assertThat(existing.getDownloadUrl()).isEqualTo(DOWNLOAD_URL);
    }

    @Test
    void rejectsAChangeOfTypeAndSavesNothing() {
        PhysicalProduct existing = new PhysicalProduct(7L, "Lamp", "Lamp", Category.HOME, BigDecimal.ONE, true, 2L,
                1, null);
        when(productDatabaseService.findActiveById(7L)).thenReturn(Optional.of(existing));
        UpdateProductCommand command = new UpdateProductCommand(7L, ProductType.DIGITAL, "New", "New",
                Category.BOOKS, BigDecimal.TEN, null, null, DOWNLOAD_URL);

        assertThatThrownBy(() -> updateProductService.update(command))
                .isInstanceOf(ProductTypeChangeException.class);
        verify(productDatabaseService, never()).save(any());
        assertThat(existing.getName()).isEqualTo("Lamp");
    }

    @Test
    void throwsWhenTheProductIsNotFound() {
        when(productDatabaseService.findActiveById(404L)).thenReturn(Optional.empty());
        UpdateProductCommand command = new UpdateProductCommand(404L, ProductType.PHYSICAL, "New", "New",
                Category.HOME, BigDecimal.ONE, 1, null, null);

        assertThatThrownBy(() -> updateProductService.update(command))
                .isInstanceOf(ProductNotFoundException.class);
        verify(productDatabaseService, never()).save(any());
    }
}
