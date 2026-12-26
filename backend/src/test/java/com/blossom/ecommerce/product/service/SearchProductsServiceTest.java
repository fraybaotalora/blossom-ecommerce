package com.blossom.ecommerce.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.domain.ProductFilter;
import com.blossom.ecommerce.shared.web.PageQuery;
import com.blossom.ecommerce.shared.web.PageResult;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SearchProductsServiceTest {

    @Mock
    private ProductDatabaseService productDatabaseService;

    @InjectMocks
    private SearchProductsService searchProductsService;

    @Test
    void passesTheFilterAndThePageToTheDatabaseAndReturnsItsResult() {
        ProductFilter filter = new ProductFilter("lamp", Category.HOME, new BigDecimal("10.00"),
                new BigDecimal("50.00"));
        PageQuery page = new PageQuery(3, 7);
        PhysicalProduct lamp = new PhysicalProduct(4L, "Lamp", "Lamp", Category.HOME, new BigDecimal("34.50"), true,
                0L, 3, null);
        PageResult<Product> expected = new PageResult<>(List.of(lamp), 3, 7, 25);
        when(productDatabaseService.search(filter, page)).thenReturn(expected);

        PageResult<Product> result = searchProductsService.search(filter, page);

        verify(productDatabaseService).search(filter, page);
        assertThat(result).isSameAs(expected);
    }
}
