package com.blossom.ecommerce.shared.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.blossom.ecommerce.shared.exceptions.DomainException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PageQueryTest {

    @ParameterizedTest
    @CsvSource({"0, 1", "0, 100", "7, 20"})
    void acceptsValuesWithinBounds(int page, int size) {
        PageQuery query = new PageQuery(page, size);

        assertThat(query.page()).isEqualTo(page);
        assertThat(query.size()).isEqualTo(size);
    }

    @ParameterizedTest
    @CsvSource({"-1, 20", "0, 0", "0, -5", "0, 101"})
    void rejectsValuesOutOfBounds(int page, int size) {
        assertThatThrownBy(() -> new PageQuery(page, size)).isInstanceOf(DomainException.class);
    }
}
