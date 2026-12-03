package hu.congressline.pcs.security;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class RandomUtilTest {

    private static final int EXPECTED_LENGTH = 20;
    private static final int SAMPLE_SIZE = 50;
    private static final String ALPHANUMERIC_PATTERN = "[a-zA-Z0-9]+";

    @Test
    void generateRandomAlphanumericString_hasExpectedLengthAndIsAlphanumeric() {
        String result = RandomUtil.generateRandomAlphanumericString();

        assertThat(result).hasSize(EXPECTED_LENGTH);
        assertThat(result).matches(ALPHANUMERIC_PATTERN);
    }

    @Test
    void generateRandomAlphanumericString_producesDistinctValues() {
        long distinctCount = IntStream.range(0, SAMPLE_SIZE).mapToObj(i -> RandomUtil.generateRandomAlphanumericString()).distinct().count();

        assertThat(distinctCount).isEqualTo(SAMPLE_SIZE);
    }

    @Test
    void generatePassword_isAlphanumericWithExpectedLength() {
        assertThat(RandomUtil.generatePassword()).hasSize(EXPECTED_LENGTH).matches(ALPHANUMERIC_PATTERN);
    }

    @Test
    void generateActivationKey_isAlphanumericWithExpectedLength() {
        assertThat(RandomUtil.generateActivationKey()).hasSize(EXPECTED_LENGTH).matches(ALPHANUMERIC_PATTERN);
    }

    @Test
    void generateResetKey_isAlphanumericWithExpectedLength() {
        assertThat(RandomUtil.generateResetKey()).hasSize(EXPECTED_LENGTH).matches(ALPHANUMERIC_PATTERN);
    }
}
