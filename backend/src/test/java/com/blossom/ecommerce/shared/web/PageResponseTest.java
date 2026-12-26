package com.blossom.ecommerce.shared.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PageResponseTest {

    @Test
    void convertsTheContentInOrderAndCopiesThePageFields() {
        PageResult<Integer> result = new PageResult<>(List.of(11, 22, 33), 2, 4, 10);

        PageResponse<String> response = PageResponse.from(result, value -> "item " + value);

        assertThat(response.content()).containsExactly("item 11", "item 22", "item 33");
        assertThat(response.page()).isEqualTo(2);
        assertThat(response.size()).isEqualTo(4);
        assertThat(response.totalElements()).isEqualTo(10L);
        assertThat(response.totalPages()).isEqualTo(3);
    }

    @Test
    void returnsAnEmptyContentAndZeroTotalsWhenNothingMatches() {
        PageResult<Integer> result = new PageResult<>(List.of(), 0, 20, 0);

        PageResponse<String> response = PageResponse.from(result, value -> "item " + value);

        assertThat(response.content()).isEmpty();
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(20);
        assertThat(response.totalElements()).isZero();
        assertThat(response.totalPages()).isZero();
    }
}
