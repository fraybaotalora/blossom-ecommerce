package com.blossom.ecommerce.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blossom.ecommerce.order.database.OrderDatabaseService;
import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.domain.OrderItem;
import com.blossom.ecommerce.order.exceptions.IdempotencyKeyReusedException;
import com.blossom.ecommerce.order.exceptions.ProductNotAvailableException;
import com.blossom.ecommerce.order.service.command.CreateOrderCommand;
import com.blossom.ecommerce.order.service.command.OrderItemCommand;
import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.DigitalProduct;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.exceptions.InsufficientStockException;
import com.blossom.ecommerce.shared.exceptions.DomainException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreateOrderServiceTest {

    private static final Long USER_ID = 9L;
    private static final String DOWNLOAD_URL = "https://downloads.example.com/guide.epub";
    private static final UUID KEY = UUID.fromString("3f2b8c1e-5d4a-4e6f-9a7b-1c2d3e4f5a6b");
    private static final UUID OTHER_KEY = UUID.fromString("8a1d2e3f-4b5c-4d6e-8f70-123456789abc");
    private static final String REUSED_MESSAGE =
            "The Idempotency-Key was already used for an order with different products or quantities";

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

    static Stream<Arguments> productsNowUnavailableOrSoldOut() {
        return Stream.of(
                Arguments.of(List.of()),
                Arguments.of(List.of(soldOutLamp())));
    }

    private static PhysicalProduct soldOutLamp() {
        return new PhysicalProduct(1L, "Desk lamp", "Dimmable lamp", Category.HOME, new BigDecimal("34.50"),
                true, 2L, 0, null);
    }

    /** An order of the user placed earlier with the key, buying two desk lamps. */
    private static Order placedWithKey(UUID key) {
        PhysicalProduct lamp = new PhysicalProduct(1L, "Desk lamp", "Dimmable lamp", Category.HOME,
                new BigDecimal("34.50"), true, 2L, 4, null);
        return new Order(7L, USER_ID, Instant.parse("2026-03-04T05:06:07.123456Z"),
                List.of(OrderItem.create(lamp, 2)), key);
    }

    @Test
    void aNewKeyIsSavedWithTheOrderAndLookedUpTwiceForTheUser() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(1L))).thenReturn(List.of(lamp));
        when(orderDatabaseService.findByUserIdAndIdempotencyKey(USER_ID, KEY)).thenReturn(Optional.empty());
        when(orderDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        createOrderService.create(new CreateOrderCommand(USER_ID, List.of(item(1L, 1)), KEY));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderDatabaseService).save(captor.capture());
        assertThat(captor.getValue().getIdempotencyKey()).isEqualTo(KEY);
        verify(orderDatabaseService, times(2)).findByUserIdAndIdempotencyKey(USER_ID, KEY);
    }

    @Test
    void anOrderFoundOnTheFirstLookIsReturnedWithoutLockingOrSavingAnything() {
        setUpProducts();
        Order placed = placedWithKey(KEY);
        when(orderDatabaseService.findByUserIdAndIdempotencyKey(USER_ID, KEY)).thenReturn(Optional.of(placed));

        Order result = createOrderService.create(new CreateOrderCommand(USER_ID, List.of(item(1L, 2)), KEY));

        assertThat(result).isSameAs(placed);
        verify(productDatabaseService, never()).lockActiveByIds(any());
        verify(productDatabaseService, never()).save(any());
        verify(orderDatabaseService, never()).save(any());
    }

    @Test
    void anOrderFoundOnlyOnTheSecondLookIsReturnedWithoutSavingProductsOrOrder() {
        setUpProducts();
        Order placed = placedWithKey(KEY);
        when(productDatabaseService.lockActiveByIds(List.of(1L))).thenReturn(List.of(lamp));
        when(orderDatabaseService.findByUserIdAndIdempotencyKey(USER_ID, KEY))
                .thenReturn(Optional.empty(), Optional.of(placed));

        Order result = createOrderService.create(new CreateOrderCommand(USER_ID, List.of(item(1L, 2)), KEY));

        assertThat(result).isSameAs(placed);
        assertThat(lamp.getStock()).isEqualTo(4);
        verify(productDatabaseService, never()).save(any());
        verify(orderDatabaseService, never()).save(any());
    }

    @ParameterizedTest
    @MethodSource("productsNowUnavailableOrSoldOut")
    void theOrderFoundOnTheSecondLookWinsOverProductsThatAreUnavailableOrSoldOut(List<Product> locked) {
        setUpProducts();
        Order placed = placedWithKey(KEY);
        when(productDatabaseService.lockActiveByIds(List.of(1L))).thenReturn(locked);
        when(orderDatabaseService.findByUserIdAndIdempotencyKey(USER_ID, KEY))
                .thenReturn(Optional.empty(), Optional.of(placed));

        Order result = createOrderService.create(new CreateOrderCommand(USER_ID, List.of(item(1L, 2)), KEY));

        assertThat(result).isSameAs(placed);
        verify(productDatabaseService, never()).save(any());
        verify(orderDatabaseService, never()).save(any());
    }

    @Test
    void theFirstLookHappensBeforeTheLockAndTheSecondLookAfterIt() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(1L))).thenReturn(List.of(lamp));
        when(orderDatabaseService.findByUserIdAndIdempotencyKey(USER_ID, KEY)).thenReturn(Optional.empty());
        when(orderDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        createOrderService.create(new CreateOrderCommand(USER_ID, List.of(item(1L, 1)), KEY));

        InOrder inOrder = inOrder(orderDatabaseService, productDatabaseService);
        inOrder.verify(orderDatabaseService).findByUserIdAndIdempotencyKey(USER_ID, KEY);
        inOrder.verify(productDatabaseService).lockActiveByIds(List.of(1L));
        inOrder.verify(orderDatabaseService).findByUserIdAndIdempotencyKey(USER_ID, KEY);
        inOrder.verify(orderDatabaseService).save(any());
    }

    @Test
    void aKeyUsedForOtherProductsIsRejectedOnTheFirstLookWithoutLocking() {
        setUpProducts();
        when(orderDatabaseService.findByUserIdAndIdempotencyKey(USER_ID, KEY))
                .thenReturn(Optional.of(placedWithKey(KEY)));
        CreateOrderCommand command = new CreateOrderCommand(USER_ID, List.of(item(1L, 3)), KEY);

        assertThatThrownBy(() -> createOrderService.create(command))
                .isInstanceOf(IdempotencyKeyReusedException.class)
                .hasMessage(REUSED_MESSAGE);
        verify(productDatabaseService, never()).lockActiveByIds(any());
        verify(productDatabaseService, never()).save(any());
        verify(orderDatabaseService, never()).save(any());
    }

    @Test
    void aKeyUsedForOtherProductsIsRejectedOnTheSecondLookWithoutSavingAnything() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(2L))).thenReturn(List.of(guide));
        when(orderDatabaseService.findByUserIdAndIdempotencyKey(USER_ID, KEY))
                .thenReturn(Optional.empty(), Optional.of(placedWithKey(KEY)));
        CreateOrderCommand command = new CreateOrderCommand(USER_ID, List.of(item(2L, 1)), KEY);

        assertThatThrownBy(() -> createOrderService.create(command))
                .isInstanceOf(IdempotencyKeyReusedException.class)
                .hasMessage(REUSED_MESSAGE);
        verify(productDatabaseService, never()).save(any());
        verify(orderDatabaseService, never()).save(any());
    }

    @Test
    void aDifferentKeyIsLookedUpOnlyWithItself() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(1L))).thenReturn(List.of(lamp));
        when(orderDatabaseService.findByUserIdAndIdempotencyKey(USER_ID, OTHER_KEY)).thenReturn(Optional.empty());
        when(orderDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Order order = createOrderService.create(new CreateOrderCommand(USER_ID, List.of(item(1L, 1)), OTHER_KEY));

        assertThat(order.getIdempotencyKey()).isEqualTo(OTHER_KEY);
        verify(orderDatabaseService, never()).findByUserIdAndIdempotencyKey(USER_ID, KEY);
    }

    @Test
    void locksExactlyTheRequestedProductsInTheRequestedOrder() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(3L, 1L, 2L))).thenReturn(List.of(kettle, lamp, guide));
        when(orderDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        createOrderService.create(new CreateOrderCommand(USER_ID,
                List.of(item(3L, 1), item(1L, 2), item(2L, 1)), KEY));

        verify(productDatabaseService).lockActiveByIds(List.of(3L, 1L, 2L));
    }

    @Test
    void savesTheReducedPhysicalProductsAndNeverTheDigitalOnes() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(1L, 2L))).thenReturn(List.of(lamp, guide));
        when(orderDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        createOrderService.create(new CreateOrderCommand(USER_ID, List.of(item(1L, 1), item(2L, 1)), KEY));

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

        Order order = createOrderService.create(new CreateOrderCommand(USER_ID, List.of(item(2L, 1000)), KEY));

        assertThat(order.total()).isEqualTo(new BigDecimal("18000.00"));
        verify(productDatabaseService, never()).save(any());
    }

    @Test
    void savesTheOrderWithTheUserAndItsItemsInTheRequestedOrderAtTheServerPrices() {
        setUpProducts();
        when(productDatabaseService.lockActiveByIds(List.of(3L, 1L, 2L))).thenReturn(List.of(kettle, lamp, guide));
        when(orderDatabaseService.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = createOrderService.create(new CreateOrderCommand(USER_ID,
                List.of(item(3L, 1), item(1L, 2), item(2L, 1)), KEY));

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
        CreateOrderCommand command = new CreateOrderCommand(USER_ID, items, KEY);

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
        CreateOrderCommand command = new CreateOrderCommand(USER_ID, items, KEY);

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
        CreateOrderCommand command = new CreateOrderCommand(USER_ID, List.of(item(1L, 1), item(1L, 1)), KEY);

        assertThatThrownBy(() -> createOrderService.create(command))
                .isInstanceOf(DomainException.class)
                .hasMessage("An order cannot list a product twice");
        verify(productDatabaseService, never()).save(any());
        verify(orderDatabaseService, never()).save(any());
    }

    @Test
    void anOrderWithoutItemsFailsAndSavesNothing() {
        when(productDatabaseService.lockActiveByIds(List.of())).thenReturn(List.of());
        CreateOrderCommand command = new CreateOrderCommand(USER_ID, List.of(), KEY);

        assertThatThrownBy(() -> createOrderService.create(command))
                .isInstanceOf(DomainException.class)
                .hasMessage("An order needs at least one item");
        verify(orderDatabaseService, never()).save(any());
    }
}
