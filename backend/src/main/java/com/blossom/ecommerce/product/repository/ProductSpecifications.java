package com.blossom.ecommerce.product.repository;

import com.blossom.ecommerce.product.domain.Category;
import com.blossom.ecommerce.product.domain.ProductFilter;
import com.blossom.ecommerce.product.repository.entity.ProductEntity;
import java.math.BigDecimal;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.springframework.data.jpa.domain.Specification;

/** The conditions of a product search. */
public final class ProductSpecifications {

    private static final String NAME = "name";
    private static final String CATEGORY = "category";
    private static final String PRICE = "price";
    private static final String ACTIVE = "active";

    private static final char LIKE_ESCAPE = '\\';

    private ProductSpecifications() {
    }

    /** Active products that meet every criterion of the filter. */
    public static Specification<ProductEntity> matching(ProductFilter filter) {
        return Specification.allOf(
                isActive(),
                nameContains(filter.name()),
                hasCategory(filter.category()),
                priceAtLeast(filter.minPrice()),
                priceAtMost(filter.maxPrice()));
    }

    private static Specification<ProductEntity> isActive() {
        return (root, query, builder) -> builder.isTrue(root.get(ACTIVE));
    }

    private static Specification<ProductEntity> nameContains(String text) {
        if (text == null) {
            return Specification.unrestricted();
        }
        String pattern = "%" + escapeLike(text) + "%";
        // ilike is not part of JPA. It lets the database compare both sides ignoring case.
        return (root, query, builder) -> ((HibernateCriteriaBuilder) builder)
                .ilike(root.get(NAME), pattern, LIKE_ESCAPE);
    }

    private static Specification<ProductEntity> hasCategory(Category category) {
        if (category == null) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.equal(root.get(CATEGORY), category);
    }

    private static Specification<ProductEntity> priceAtLeast(BigDecimal minPrice) {
        if (minPrice == null) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.greaterThanOrEqualTo(root.get(PRICE), minPrice);
    }

    private static Specification<ProductEntity> priceAtMost(BigDecimal maxPrice) {
        if (maxPrice == null) {
            return Specification.unrestricted();
        }
        return (root, query, builder) -> builder.lessThanOrEqualTo(root.get(PRICE), maxPrice);
    }

    /** Makes the wildcards of LIKE, and the escape character itself, match only themselves. */
    private static String escapeLike(String text) {
        String escape = String.valueOf(LIKE_ESCAPE);
        return text.replace(escape, escape + escape)
                .replace("%", escape + "%")
                .replace("_", escape + "_");
    }
}
