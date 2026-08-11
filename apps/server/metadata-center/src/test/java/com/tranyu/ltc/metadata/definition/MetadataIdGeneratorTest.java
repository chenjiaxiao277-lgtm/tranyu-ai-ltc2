package com.tranyu.ltc.metadata.definition;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MetadataIdGeneratorTest {
    @Test
    void shouldGenerateIncreasingPositiveIds() {
        MetadataIdGenerator generator = new MetadataIdGenerator(7);

        long first = generator.nextId();
        long second = generator.nextId();

        assertThat(first).isPositive();
        assertThat(second).isGreaterThan(first);
    }

    @Test
    void shouldRejectOutOfRangeNodeId() {
        assertThatThrownBy(() -> new MetadataIdGenerator(1024))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
