package com.blossom.ecommerce.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecommerce.order.database.OrderDatabaseService;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.exceptions.ProductNotAvailableException;
import com.blossom.ecommerce.order.service.command.CreateOrderCommand;
import com.blossom.ecommerce.order.service.command.OrderItemCommand;
import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.exceptions.InsufficientStockException;
import com.blossom.ecommerce.shared.exceptions.DomainException;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreateOrderServiceTest {

    private static final Long USER_ID = 9L;
    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";

    @Mock
    private ProductDatabaseService productDatabaseService;

    @Mock
    private OrderDatabaseService orderDatabaseService;

    @InjectMocks
    private CreateOrderService createOrderService;

    private PhysicalProduct lamp;
    private PhysicalProduct kettle;
    private DigitalProduct guide;

    static Stream<Arguments> itemsWithAnUnavailableProduct() {
        return Stream.of(
                Arguments.of(List.of(item(99L, 1), item(1L, 1)), 99L),
                Arguments.of(List.of(item(1L, 1), item(99L, 1)), 99L));
    }

    static Stream<Arguments> itemsWithNotEnoughStock() {
        return Stream.of(
                Arguments.of(List.of(item(1L, 5)), "Desk lamp", 4),
                Arguments.of(List.of(item(3L, 2), item(1L, 5)), "Desk lamp", 4));
    }

    private static OrderItemCommand item(Long productId, int quantity) {
        return new OrderItemCommand(productId, quantity);
    }

    private void setUpProducts() {
        lamp = new PhysicalProduct(1L, "Desk lamp", "Dimmable lamp", Category.HOME, new BigDecimal("34.50"),
                true, 2L, 4, new BigDecimal("0.960"));
        kettle = new PhysicalProduct(3L, "Kettle", "Steel kettle", Category.HOME, new BigDecimal("24.90"),
                true, 5L, 10, null);
        guide = new DigitalProduct(2L, "Guide", "E-book", Category.BOOKS, new BigDecimal("18.00"), true, 1L,
                DOWNLOAD_URL);
    }

    @Test
    void locksExactlyTheRequestedProductsInTheRequestedOrder() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(3L, 1L, 2L))).thenReturn(List.of(kettle, lamp, guide));
        when(orderDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        createOrderService.create(new CreateOrderCommand(USER_ID,
                List.of(item(3L, 1), item(1L, 2), item(2L, 1))));

        verify(productDatabaseService).lockActiveByIds(List.of(3L, 1L, 2L));
    }

    @Test
    void savesTheReducedPhysicalProductsAndNeverTheDigitalOnes() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(1L, 2L))).thenReturn(List.of(lamp, guide));
        when(orderDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        createOrderService.create(new CreateOrderCommand(USER_ID, List.of(item(1L, 1), item(2L, 1))));

        verify(productDatabaseService).save(lamp);
        verify(productDatabaseService, never()).save(guide);
        verify(productDatabaseService, times(1)).save(any());
        assertThat(lamp.getStock()).isEqualTo(3);
    }

    @Test
    void digitalProductsIgnoreTheRequestedQuantity() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(2L))).thenReturn(List.of(guide));
        when(orderDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Order order = createOrderService.create(new CreateOrderCommand(USER_ID, List.of(item(2L, 1000))));

        assertThat(order.total()).isEqualTo(new BigDecimal("18000.00"));
        verify(productDatabaseService, never()).save(any());
    }

    @Test
    void savesTheOrderWithTheUserAndItsItemsInTheRequestedOrderAtTheServerPrices() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(3L, 1L, 2L))).thenReturn(List.of(kettle, lamp, guide));
        when(orderDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = createOrderService.create(new CreateOrderCommand(USER_ID,
                List.of(item(3L, 1), item(1L, 2), item(2L, 1))));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderDatabaseService).save(captor.capture());
        Order saved = captor.getValue();
        assertThat(result).isSameAs(saved);
        assertThat(saved.getId()).isNull();
        assertThat(saved.getUserId()).isEqualTo(USER_ID);
        assertThat(saved.getItems()).hasSize(3);
        assertThat(saved.getItems().get(0).getProductId()).isEqualTo(3L);
        assertThat(saved.getItems().get(0).getProductName()).isEqualTo("Kettle");
        assertThat(saved.getItems().get(0).getUnitPrice()).isEqualTo(new BigDecimal("24.90"));
        assertThat(saved.getItems().get(0).getQuantity()).isEqualTo(1);
        assertThat(saved.getItems().get(1).getProductId()).isEqualTo(1L);
        assertThat(saved.getItems().get(1).getProductName()).isEqualTo("Desk lamp");
        assertThat(saved.getItems().get(1).getUnitPrice()).isEqualTo(new BigDecimal("34.50"));
        assertThat(saved.getItems().get(1).getQuantity()).isEqualTo(2);
        assertThat(saved.getItems().get(2).getProductId()).isEqualTo(2L);
        assertThat(saved.getItems().get(2).getUnitPrice()).isEqualTo(new BigDecimal("18.00"));
        assertThat(saved.total()).isEqualTo(new BigDecimal("111.90"));
    }

    @ParameterizedTest
    @MethodSource("itemsWithAnUnavailableProduct")
    void anUnavailableProductFailsWithItsIdAndSavesNothing(List<OrderItemCommand> items, Long missingId) {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(any())).thenReturn(List.of(lamp));
        CreateOrderCommand command = new CreateOrderCommand(USER_ID, items);

        assertThatThrownBy(() -> createOrderService.create(command))
                .isInstanceOf(ProductNotAvailableException.class)
                .hasMessage("Product " + missingId + " is not available");
        verify(productDatabaseService, never()).save(any());
        verify(orderDatabaseService, never()).save(any());
    }

    @ParameterizedTest
    @MethodSource("itemsWithNotEnoughStock")
    void notEnoughStockFailsAndSavesNothing(List<OrderItemCommand> items, String productName, int available) {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(any())).thenReturn(List.of(lamp, kettle));
        CreateOrderCommand command = new CreateOrderCommand(USER_ID, items);

        assertThatThrownBy(() -> createOrderService.create(command))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessage("Not enough stock of \"" + productName + "\" (product 1). Units available: " + available);
        assertThat(lamp.getStock()).isEqualTo(available);
        verify(productDatabaseService, never()).save(any());
        verify(orderDatabaseService, never()).save(any());
    }

    @Test
    void aProductListedTwiceFailsAndSavesNothing() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(any())).thenReturn(List.of(lamp));
        CreateOrderCommand command = new CreateOrderCommand(USER_ID, List.of(item(1L, 1), item(1L, 1)));

        assertThatThrownBy(() -> createOrderService.create(command))
                .isInstanceOf(DomainException.class)
                .hasMessage("An order cannot list a product twice");
        verify(productDatabaseService, never()).save(any());
        verify(orderDatabaseService, never()).save(any());
    }

    @Test
    void anOrderWithoutItemsFailsAndSavesNothing() {
        when(productDatabaseService.lockActiveByIds(List.of())).thenReturn(List.of());
        CreateOrderCommand command = new CreateOrderCommand(USER_ID, List.of());

        assertThatThrownBy(() -> createOrderService.create(command))
                .isInstanceOf(DomainException.class)
                .hasMessage("An order needs at least one item");
        verify(orderDatabaseService, never()).save(any());
    }
}
