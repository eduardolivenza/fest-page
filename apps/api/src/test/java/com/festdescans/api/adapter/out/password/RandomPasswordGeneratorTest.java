package com.festdescans.api.adapter.out.password;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RandomPasswordGeneratorTest {

    private final RandomPasswordGenerator generator = new RandomPasswordGenerator();

    @Test
    void generatesReadableGroupsWithoutLookAlikes() {
        for (int i = 0; i < 200; i++) {
            assertThat(generator.generate()).hasSize(19).matches("([a-km-zA-HJ-NP-Z2-9]{4}-){3}[a-km-zA-HJ-NP-Z2-9]{4}");
        }
    }

    @Test
    void neverRepeats() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            assertThat(seen.add(generator.generate())).isTrue();
        }
    }
}
