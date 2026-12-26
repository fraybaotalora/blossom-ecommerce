package com.blossom.ecommerce.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecommerce.order.database.OrderDatabaseService;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.domain.OrderItem;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.shared.web.PageQuery;
import com.blossom.ecommerce.shared.web.PageResult;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetMyOrdersServiceTest {

    @Mock
    private OrderDatabaseService orderDatabaseService;

    @InjectMocks
    private GetMyOrdersService getMyOrdersService;

    @Test
    void returnsThePageFoundForTheRequestedUserAndPage() {
        PageQuery page = new PageQuery(2, 5);
        PhysicalProduct lamp = new PhysicalProduct(1L, "Desk lamp", "Lamp", Category.HOME, new BigDecimal("34.50"),
                true, 2L, 4, null);
        Order order = Order.create(9L, List.of(OrderItem.create(lamp, 2)), UUID.randomUUID());
        PageResult<Order> found = new PageResult<>(List.of(order), 2, 5, 11L);
        when(orderDatabaseService.findByUserId(9L, page)).thenReturn(found);

        PageResult<Order> result = getMyOrdersService.get(9L, page);

        assertThat(result).isSameAs(found);
        verify(orderDatabaseService).findByUserId(9L, page);
    }

    @Test
    void returnsAnEmptyPageWhenTheUserHasNoOrders() {
        PageQuery page = new PageQuery(0, 20);
        when(orderDatabaseService.findByUserId(4L, page)).thenReturn(new PageResult<>(List.of(), 0, 20, 0L));

        PageResult<Order> result = getMyOrdersService.get(4L, page);

        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isZero();
        assertThat(result.totalPages()).isZero();
        verify(orderDatabaseService, never()).save(any());
    }
}
