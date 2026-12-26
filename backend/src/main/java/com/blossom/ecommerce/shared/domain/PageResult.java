package com.blossom.ecommerce.shared.domain;

import java.util.List;

/** One page of results together with the size of the whole result set. */
public record PageResult<T>(List<T> content, int page, int size, long totalElements) {

    public PageResult {
        content = List.copyOf(content);
    }

    public int totalPages() {
        return size == 0 ? 0 : Math.toIntExact(Math.ceilDiv(totalElements, size));
    }
}
