package com.blossom.ecommerce.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.exceptions.ProductNotFoundException;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteProductServiceTest {

    @Mock
    private ProductDatabaseService productDatabaseService;

    @InjectMocks
    private DeleteProductService deleteProductService;

    @Test
    void savesTheSameProductDeactivated() {
        PhysicalProduct product = new PhysicalProduct(6L, "Lamp", "Lamp", Category.HOME, BigDecimal.ONE, true, 1L,
                2, null);
        when(productDatabaseService.findActiveById(6L)).thenReturn(Optional.of(product));

        deleteProductService.delete(6L);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productDatabaseService).save(captor.capture());
        assertThat(captor.getValue()).isSameAs(product);
        assertThat(captor.getValue().isActive()).isFalse();
    }

    @Test
    void throwsWhenTheProductIsNotFound() {
        when(productDatabaseService.findActiveById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> deleteProductService.delete(404L))
                .isInstanceOf(ProductNotFoundException.class);
        verify(productDatabaseService, never()).save(any());
    }
}
