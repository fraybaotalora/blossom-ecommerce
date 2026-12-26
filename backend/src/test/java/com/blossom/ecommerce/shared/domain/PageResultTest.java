package com.blossom.ecommerce.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PageResultTest {

    @ParameterizedTest
    @CsvSource({"0, 10, 0", "1, 10, 1", "10, 10, 1", "11, 10, 2", "0, 0, 0"})
    void computesTotalPages(long totalElements, int size, int expected) {
        assertThat(new PageResult<>(List.of(), 0, size, totalElements).totalPages()).isEqualTo(expected);
    }

    @Test
    void keepsAnImmutableCopyOfTheContent() {
        List<String> source = new ArrayList<>(List.of("first"));

        PageResult<String> result = new PageResult<>(source, 0, 10, 1);
        source.add("second");

        assertThat(result.content()).containsExactly("first");
        assertThatThrownBy(() -> result.content().add("third"))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
