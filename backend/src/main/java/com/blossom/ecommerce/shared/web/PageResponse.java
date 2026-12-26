package com.blossom.ecommerce.shared.web;

import java.util.List;
import java.util.function.Function;

/** The body of a paginated response. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <S, T> PageResponse<T> from(PageResult<S> result, Function<? super S, T> toContent) {
        List<T> content = result.content().stream().map(toContent).toList();
        return new PageResponse<>(content, result.page(), result.size(), result.totalElements(), result.totalPages());
    }
}
