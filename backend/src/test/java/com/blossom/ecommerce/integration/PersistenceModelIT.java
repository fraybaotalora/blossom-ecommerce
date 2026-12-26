package com.blossom.ecommerce.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.blossom.ecommerce.identity.domain.Role;
import com.blossom.ecommerce.identity.repository.entity.UserEntity;
import com.blossom.ecommerce.order.repository.entity.OrderEntity;
import com.blossom.ecommerce.order.repository.entity.OrderItemEntity;
import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.repository.entity.DigitalProductEntity;
import com.blossom.ecommerce.product.repository.entity.PhysicalProductEntity;
import com.blossom.ecommerce.product.repository.entity.ProductEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Every test is rolled back, so the shared database keeps only the seed data. */
@Transactional
class PersistenceModelIT extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savesAndReadsBothProductSubtypes() {
        PhysicalProductEntity physical = physicalProduct();
        DigitalProductEntity digital = digitalProduct();
        entityManager.persist(physical);
        entityManager.persist(digital);
        flushAndClear();

        ProductEntity readPhysical = entityManager.find(ProductEntity.class, physical.getId());
        ProductEntity readDigital = entityManager.find(ProductEntity.class, digital.getId());

        assertThat(readPhysical).isInstanceOfSatisfying(PhysicalProductEntity.class, product -> {
            assertThat(product.getName()).isEqualTo("Keyboard");
            assertThat(product.getCategory()).isEqualTo(Category.ELECTRONICS);
            assertThat(product.getPrice()).isEqualByComparingTo("49.90");
            assertThat(product.getStock()).isEqualTo(5);
            assertThat(product.getWeight()).isEqualByComparingTo("0.750");
            assertThat(product.isActive()).isTrue();
            assertThat(product.getVersion()).isZero();
        });
        assertThat(readDigital).isInstanceOfSatisfying(DigitalProductEntity.class, product ->
                assertThat(product.getDownloadUrl()).isEqualTo("https://example.com/ebook"));
        assertThat(jdbcTemplate.queryForList("SELECT type FROM products WHERE id IN (?, ?) ORDER BY type",
                String.class, physical.getId(), digital.getId()))
                .containsExactly("DIGITAL", "PHYSICAL");
    }

    @Test
    void savesAndReadsAnOrderWithSeveralItems() {
        UserEntity user = user("buyer@example.com");
        PhysicalProductEntity physical = physicalProduct();
        DigitalProductEntity digital = digitalProduct();
        entityManager.persist(user);
        entityManager.persist(physical);
        entityManager.persist(digital);

        OrderEntity order = new OrderEntity();
        order.setUser(user);
        order.setCreatedAt(Instant.now().truncatedTo(ChronoUnit.MICROS));
        order.getItems().add(item(order, physical, 2));
        order.getItems().add(item(order, digital, 1));
        entityManager.persist(order);
        flushAndClear();

        OrderEntity read = entityManager.find(OrderEntity.class, order.getId());

        assertThat(Hibernate.isInitialized(read.getUser())).isFalse();
        assertThat(Hibernate.isInitialized(read.getItems())).isFalse();
        assertThat(read.getUser().getEmail()).isEqualTo("buyer@example.com");
        assertThat(read.getUser().getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(read.getCreatedAt()).isEqualTo(order.getCreatedAt());
        assertThat(read.getItems())
                .extracting(OrderItemEntity::getProductName, OrderItemEntity::getQuantity,
                        item -> item.getProduct().getId())
                .containsExactlyInAnyOrder(
                        tuple("Keyboard", 2, physical.getId()),
                        tuple("E-book", 1, digital.getId()));
        assertThat(read.getItems())
                .allSatisfy(item -> assertThat(item.getUnitPrice()).isPositive());
    }

    @Test
    void rejectsAStaleProductUpdate() {
        PhysicalProductEntity product = physicalProduct();
        entityManager.persist(product);
        flushAndClear();

        PhysicalProductEntity stale = entityManager.find(PhysicalProductEntity.class, product.getId());
        entityManager.detach(stale);
        entityManager.find(PhysicalProductEntity.class, product.getId()).setStock(4);
        flushAndClear();
        stale.setStock(3);

        assertThatThrownBy(() -> entityManager.merge(stale)).isInstanceOf(OptimisticLockException.class);
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            PHYSICAL, ELECTRONICS, 10.00, 1,  ,                    ''
            DIGITAL,  BOOKS,       0.00,   ,  https://example.com, ''
            SERVICE,  BOOKS,       10.00, 1,  https://example.com, ck_products_type
            PHYSICAL, TOYS,        10.00, 1,  ,                    ck_products_category
            PHYSICAL, BOOKS,       -0.01, 1,  ,                    ck_products_price
            PHYSICAL, BOOKS,       10.00, -1, ,                    ck_products_stock
            PHYSICAL, BOOKS,       10.00,   ,  ,                   ck_products_physical_stock
            DIGITAL,  BOOKS,       10.00,   ,  ,                   ck_products_digital_url
            """)
    void enforcesProductConstraints(String type, String category, BigDecimal price, Integer stock,
            String downloadUrl, String violatedConstraint) {
        Runnable insert = () -> jdbcTemplate.update("""
                INSERT INTO products (type, name, description, category, price, stock, download_url)
                VALUES (?, 'Name', 'Description', ?, ?, ?, ?)
                """, type, category, price, stock, downloadUrl);

        if (violatedConstraint.isEmpty()) {
            insert.run();
        } else {
            assertViolates(insert, violatedConstraint);
        }
    }

    @Test
    void enforcesUniqueEmail() {
        entityManager.persist(user("same@example.com"));
        entityManager.flush();

        assertViolates(() -> insertUser("same@example.com", "CUSTOMER"), "uq_users_email");
    }

    @Test
    void enforcesKnownRoles() {
        assertViolates(() -> insertUser("root@example.com", "ROOT"), "ck_users_role");
    }

    @Test
    void enforcesPositiveQuantity() {
        UserEntity user = user("buyer@example.com");
        PhysicalProductEntity product = physicalProduct();
        entityManager.persist(user);
        entityManager.persist(product);
        OrderEntity order = new OrderEntity();
        order.setUser(user);
        order.setCreatedAt(Instant.now());
        order.getItems().add(item(order, product, 0));

        assertThatThrownBy(() -> {
            entityManager.persist(order);
            entityManager.flush();
        }).hasStackTraceContaining("ck_order_items_quantity");
    }

    @Test
    void enforcesOrderOwner() {
        assertViolates(() -> jdbcTemplate.update("INSERT INTO orders (user_id) VALUES (?)", -1L),
                "fk_orders_user");
    }

    private void assertViolates(Runnable statement, String constraint) {
        assertThatThrownBy(statement::run)
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(constraint);
    }

    private void insertUser(String email, String role) {
        jdbcTemplate.update("INSERT INTO users (email, password_hash, name, role) VALUES (?, 'hash', 'Name', ?)",
                email, role);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private static UserEntity user(String email) {
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setPasswordHash("not-a-real-hash");
        user.setName("Buyer");
        user.setRole(Role.CUSTOMER);
        return user;
    }

    private static PhysicalProductEntity physicalProduct() {
        PhysicalProductEntity product = new PhysicalProductEntity();
        fill(product, "Keyboard", Category.ELECTRONICS, "49.90");
        product.setStock(5);
        product.setWeight(new BigDecimal("0.750"));
        return product;
    }

    private static DigitalProductEntity digitalProduct() {
        DigitalProductEntity product = new DigitalProductEntity();
        fill(product, "E-book", Category.BOOKS, "9.99");
        product.setDownloadUrl("https://example.com/ebook");
        return product;
    }

    private static void fill(ProductEntity product, String name, Category category, String price) {
        product.setName(name);
        product.setDescription(name + " description");
        product.setCategory(category);
        product.setPrice(new BigDecimal(price));
    }

    private static OrderItemEntity item(OrderEntity order, ProductEntity product, int quantity) {
        OrderItemEntity item = new OrderItemEntity();
        item.setOrder(order);
        item.setProduct(product);
        item.setProductName(product.getName());
        item.setUnitPrice(product.getPrice());
        item.setQuantity(quantity);
        return item;
    }
}
