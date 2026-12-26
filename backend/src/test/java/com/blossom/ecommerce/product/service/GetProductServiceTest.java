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
import com.blossom.ecommerce.product.exceptions.ProductNotFoundException;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetProductServiceTest {

    @Mock
    private ProductDatabaseService productDatabaseService;

    @InjectMocks
    private GetProductService getProductService;

    @Test
    void returnsTheActiveProduct() {
        PhysicalProduct product = new PhysicalProduct(4L, "Lamp", "Lamp", Category.HOME, BigDecimal.ONE, true, 0L,
                3, null);
        when(productDatabaseService.findActiveById(4L)).thenReturn(Optional.of(product));

        assertThat(getProductService.get(4L)).isSameAs(product);
    }

    @Test
    void throwsWhenTheProductIsNotFound() {
        when(productDatabaseService.findActiveById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> getProductService.get(404L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage("Product not found");
        verify(productDatabaseService, never()).save(any());
    }
}
