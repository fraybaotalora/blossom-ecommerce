package com.blossom.ecommerce.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blossom.ecommerce.order.domain.Order;
import com.blossom.ecommerce.order.exceptions.IdempotencyKeyReusedException;
import com.blossom.ecommerce.order.exceptions.ProductNotAvailableException;
import com.blossom.ecommerce.order.service.CreateOrderService;
import com.blossom.ecommerce.order.service.command.CreateOrderCommand;
import com.blossom.ecommerce.order.service.command.OrderItemCommand;
import com.blossom.ecommerce.product.database.ProductDatabaseService;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.PhysicalProduct;
import com.blossom.ecommerce.product.domain.Product;
import com.blossom.ecommerce.product.exceptions.InsufficientStockException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Not transactional: the purchases must commit or roll back for real, and other threads must see them.
 * Only the users and products created here are touched, and they are deleted after each test.
 */
class OrderConcurrencyIT extends AbstractIntegrationTest {

    private static final long TIMEOUT_SECONDS = 30;
    private static final long NO_PRODUCT = 999_999_999L;
    private static final String PASSWORD_HASH = "$2a$10$ICwFkiDwsrY4ta4HoSl9YO/44s1bdTCBKe6c3YKkk/pHvqS9jXVSS";

    @Autowired
    private CreateOrderService createOrderService;

    @Autowired
    private ProductDatabaseService productDatabaseService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Filled as the data is created, so that the cleanup removes it even when a test fails.
    private final List<Long> userIds = new ArrayList<>();
    private final List<Long> productIds = new ArrayList<>();

    /** The result of one purchase: either the order or the exception that stopped it. */
    private record Outcome(Order order, Throwable failure) {
    }

    @AfterEach
    void deleteWhatThisClassCreated() {
        for (long userId : userIds) {
            jdbcTemplate.update("DELETE FROM order_items WHERE order_id IN (SELECT id FROM orders WHERE user_id = ?)",
                    userId);
            jdbcTemplate.update("DELETE FROM orders WHERE user_id = ?", userId);
        }
        for (long productId : productIds) {
            jdbcTemplate.update("DELETE FROM order_items WHERE product_id = ?", productId);
            jdbcTemplate.update("DELETE FROM products WHERE id = ?", productId);
        }
        for (long userId : userIds) {
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", userId);
        }
        userIds.clear();
        productIds.clear();
    }

    @Test
    void twentyPurchasesOfOneUnitWithTenInStockLeaveExactlyTenOrders() throws Exception {
        long product = physicalProduct("Limited lamp", 10);
        long buyer = buyer();

        List<Outcome> outcomes = purchaseAll(Collections.nCopies(20, purchase(buyer, item(product, 1))));

        assertThat(succeeded(outcomes)).isEqualTo(10);
        assertThat(failures(outcomes)).hasSize(10)
                .allSatisfy(failure -> assertThat(failure).isInstanceOf(InsufficientStockException.class));
        assertThat(stockOf(product)).isZero();
        assertThat(ordersOf(buyer)).isEqualTo(10);
    }

    @Test
    void simultaneousPurchasesWithPlentyOfStockAllSucceedAndTheStockIsExact() throws Exception {
        long product = physicalProduct("Popular lamp", 1000);
        long buyer = buyer();

        List<Outcome> outcomes = purchaseAll(Collections.nCopies(20, purchase(buyer, item(product, 2))));

        assertThat(succeeded(outcomes)).isEqualTo(20);
        assertThat(failures(outcomes)).isEmpty();
        assertThat(stockOf(product)).isEqualTo(960);
        assertThat(ordersOf(buyer)).isEqualTo(20);
        assertThat(quantitySoldOf(product)).isEqualTo(40);
    }

    @Test
    void productsBoughtInOppositeOrderByManyRequestsDoNotDeadlock() throws Exception {
        long first = physicalProduct("Lamp A", 1000);
        long second = physicalProduct("Lamp B", 1000);
        long buyer = buyer();
        List<Callable<Order>> purchases = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            List<OrderItemCommand> items = i % 2 == 0
                    ? List.of(item(first, 1), item(second, 1))
                    : List.of(item(second, 1), item(first, 1));
            purchases.add(purchase(buyer, items));
        }

        List<Outcome> outcomes = purchaseAll(purchases);

        assertThat(succeeded(outcomes)).isEqualTo(20);
        assertThat(failures(outcomes)).isEmpty();
        assertThat(stockOf(first)).isEqualTo(980);
        assertThat(stockOf(second)).isEqualTo(980);
        assertThat(ordersOf(buyer)).isEqualTo(20);
    }

    @Test
    void twentySimultaneousIdenticalPurchasesWithOneKeyReturnTheSameOrderAndTakeTheStockOnce() throws Exception {
        long product = physicalProduct("Keyed lamp", 1000);
        long buyer = buyer();
        UUID key = UUID.randomUUID();

        List<Outcome> outcomes = purchaseAll(Collections.nCopies(20, keyedPurchase(buyer, key, item(product, 2))));

        assertThat(succeeded(outcomes)).isEqualTo(20);
        assertThat(failures(outcomes)).isEmpty();
        assertThat(distinctOrderIds(outcomes)).hasSize(1);
        assertThat(ordersOf(buyer)).isEqualTo(1);
        assertThat(stockOf(product)).isEqualTo(998);
        assertThat(quantitySoldOf(product)).isEqualTo(2);
    }

    @Test
    void twentySimultaneousIdenticalPurchasesWithOneKeyReturnTheSameOrderWhenTheStockIsForOneOnly()
            throws Exception {
        long product = physicalProduct("Last lamp", 1);
        long buyer = buyer();
        UUID key = UUID.randomUUID();

        List<Outcome> outcomes = purchaseAll(Collections.nCopies(20, keyedPurchase(buyer, key, item(product, 1))));

        assertThat(succeeded(outcomes)).isEqualTo(20);
        assertThat(failures(outcomes)).isEmpty();
        assertThat(distinctOrderIds(outcomes)).hasSize(1);
        assertThat(ordersOf(buyer)).isEqualTo(1);
        assertThat(stockOf(product)).isZero();
    }

    @Test
    void simultaneousPurchasesWithOneKeyAndDifferentProductsLetExactlyOneSucceed() throws Exception {
        // Twenty different products: no two purchases share a lock, so they race on the key itself.
        List<Long> products = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            products.add(physicalProduct("Keyed lamp " + i, 100));
        }
        long buyer = buyer();
        UUID key = UUID.randomUUID();
        List<Callable<Order>> purchases = new ArrayList<>();
        for (long product : products) {
            purchases.add(keyedPurchase(buyer, key, item(product, 1)));
        }

        List<Outcome> outcomes = purchaseAll(purchases);

        assertThat(succeeded(outcomes)).isEqualTo(1);
        assertThat(failures(outcomes)).hasSize(19)
                .allSatisfy(failure -> assertThat(failure).isInstanceOf(IdempotencyKeyReusedException.class));
        assertThat(ordersOf(buyer)).isEqualTo(1);
        assertThat(quantitySoldOfAll(products)).isEqualTo(1);
        assertThat(stocksOf(products)).filteredOn(stock -> stock == 99).hasSize(1);
        assertThat(stocksOf(products)).filteredOn(stock -> stock == 100).hasSize(19);
    }

    @Test
    void anOrderWhoseLastItemHasNotEnoughStockLeavesNothingBehind() {
        long plenty = physicalProduct("Plenty lamp", 5);
        long scarce = physicalProduct("Scarce lamp", 1);
        long buyer = buyer();
        CreateOrderCommand command = new CreateOrderCommand(buyer, List.of(item(plenty, 2), item(scarce, 3)),
                UUID.randomUUID());

        assertThatThrownBy(() -> createOrderService.create(command))
                .isInstanceOf(InsufficientStockException.class);

        assertNothingWasStored(buyer, plenty, 5);
        assertThat(stockOf(scarce)).isEqualTo(1);
    }

    @Test
    void anOrderWhoseLastItemIsUnavailableLeavesNothingBehind() {
        long plenty = physicalProduct("Plenty lamp", 5);
        long buyer = buyer();
        CreateOrderCommand command = new CreateOrderCommand(buyer, List.of(item(plenty, 2), item(NO_PRODUCT, 1)),
                UUID.randomUUID());

        assertThatThrownBy(() -> createOrderService.create(command))
                .isInstanceOf(ProductNotAvailableException.class)
                .hasMessage("Product " + NO_PRODUCT + " is not available");

        assertNothingWasStored(buyer, plenty, 5);
    }

    @Test
    void anAdministratorEditWithAnOlderVersionFailsAndKeepsTheStockOfThePurchase() {
        long product = physicalProduct("Desk lamp", 5);
        PhysicalProduct readBeforePurchase =
                (PhysicalProduct) productDatabaseService.findActiveById(product).orElseThrow();
        long buyer = buyer();
        createOrderService.create(new CreateOrderCommand(buyer, List.of(item(product, 2)), UUID.randomUUID()));
        readBeforePurchase.change("Edited lamp", "Edited", Category.HOME, new BigDecimal("12.00"), 9, null);

        assertThatThrownBy(() -> productDatabaseService.save(readBeforePurchase))
                .isInstanceOf(OptimisticLockingFailureException.class);

        assertThat(stockOf(product)).isEqualTo(3);
        assertThat(jdbcTemplate.queryForObject("SELECT version FROM products WHERE id = ?", Long.class, product))
                .isEqualTo(1L);
        assertThat(jdbcTemplate.queryForObject("SELECT name FROM products WHERE id = ?", String.class, product))
                .isEqualTo("Desk lamp");
    }

    private void assertNothingWasStored(long buyer, long product, int stock) {
        assertThat(ordersOf(buyer)).isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM order_items WHERE product_id = ?", Long.class,
                product)).isZero();
        assertThat(stockOf(product)).isEqualTo(stock);
    }

    private long physicalProduct(String name, int stock) {
        Product saved = productDatabaseService.save(PhysicalProduct.create(name, "Created by the concurrency tests",
                Category.HOME, new BigDecimal("10.00"), stock, null));
        productIds.add(saved.getId());
        return saved.getId();
    }

    private long buyer() {
        long id = jdbcTemplate.queryForObject("""
                INSERT INTO users (email, password_hash, name, role) VALUES (?, ?, 'Concurrency buyer', 'CUSTOMER')
                RETURNING id
                """, Long.class, "buyer-" + UUID.randomUUID() + "@blossom.test", PASSWORD_HASH);
        userIds.add(id);
        return id;
    }

    private static OrderItemCommand item(long productId, int quantity) {
        return new OrderItemCommand(productId, quantity);
    }

    private Callable<Order> purchase(long buyer, OrderItemCommand... items) {
        return purchase(buyer, List.of(items));
    }

    private Callable<Order> purchase(long buyer, List<OrderItemCommand> items) {
        return () -> createOrderService.create(new CreateOrderCommand(buyer, items, UUID.randomUUID()));
    }

    private Callable<Order> keyedPurchase(long buyer, UUID key, OrderItemCommand... items) {
        List<OrderItemCommand> list = List.of(items);
        return () -> createOrderService.create(new CreateOrderCommand(buyer, list, key));
    }

    /** Starts every purchase at the same moment and returns how each one ended. */
    private List<Outcome> purchaseAll(List<Callable<Order>> purchases) throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(purchases.size());
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Order>> futures = new ArrayList<>();
            for (Callable<Order> purchase : purchases) {
                futures.add(executor.submit(() -> {
                    awaitStart(start);
                    return purchase.call();
                }));
            }
            start.countDown();
            List<Outcome> outcomes = new ArrayList<>();
            for (Future<Order> future : futures) {
                outcomes.add(outcomeOf(future));
            }
            return outcomes;
        } finally {
            executor.shutdownNow();
            if (!executor.awaitTermination(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("The purchase threads did not stop");
            }
        }
    }

    private static void awaitStart(CountDownLatch start) {
        try {
            if (!start.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new IllegalStateException("The start signal never came");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static Outcome outcomeOf(Future<Order> future) throws InterruptedException {
        try {
            return new Outcome(future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS), null);
        } catch (ExecutionException e) {
            return new Outcome(null, e.getCause());
        } catch (TimeoutException e) {
            throw new AssertionError("A purchase did not finish in time, possibly a deadlock", e);
        }
    }

    private static long succeeded(List<Outcome> outcomes) {
        return outcomes.stream().filter(outcome -> outcome.order() != null).count();
    }

    private static List<Long> distinctOrderIds(List<Outcome> outcomes) {
        return outcomes.stream().map(outcome -> outcome.order().getId()).distinct().toList();
    }

    private static List<Throwable> failures(List<Outcome> outcomes) {
        return outcomes.stream().map(Outcome::failure).filter(failure -> failure != null).toList();
    }

    private Integer stockOf(long productId) {
        return jdbcTemplate.queryForObject("SELECT stock FROM products WHERE id = ?", Integer.class, productId);
    }

    private long ordersOf(long buyer) {
        return jdbcTemplate.queryForObject("SELECT count(*) FROM orders WHERE user_id = ?", Long.class, buyer);
    }

    private long quantitySoldOfAll(List<Long> productIds) {
        return productIds.stream().mapToLong(this::quantitySoldOf).sum();
    }

    private List<Integer> stocksOf(List<Long> productIds) {
        return productIds.stream().map(this::stockOf).toList();
    }

    private long quantitySoldOf(long productId) {
        return jdbcTemplate.queryForObject("SELECT coalesce(sum(quantity), 0) FROM order_items WHERE product_id = ?",
                Long.class, productId);
    }
}
