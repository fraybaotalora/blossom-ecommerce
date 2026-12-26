package com.blossom.ecommerce.product.domain;

import java.math.BigDecimal;

/**
 * What a product search asks for. A null criterion does not filter.
 *
 * @param name text that the name contains, ignoring case
 * @param category exact category
 * @param minPrice lowest price, inclusive
 * @param maxPrice highest price, inclusive
 */
public record ProductFilter(String name, Category category, BigDecimal minPrice, BigDecimal maxPrice) {
}
