package edu.itc.shop.service;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("IdGenerator")
class IdGeneratorTest {

    private static final String FORMAT = "ORD-[0-9A-Z]{8}";
    private static final Set<String> issuedIds = new HashSet<>();

    private final IdGenerator generator = new IdGenerator();

    @RepeatedTest(value = 200, name = "id {currentRepetition}/{totalRepetitions}")
    void nextOrderIdIsWellFormedAndUnique(RepetitionInfo info) {
        String id = generator.nextOrderId();

        assertThat(id)
                .as("repetition %d/%d: format of %s", info.getCurrentRepetition(), info.getTotalRepetitions(), id)
                .matches(FORMAT);
        assertThat(issuedIds.add(id))
                .as("repetition %d/%d: %s collides with an earlier id", info.getCurrentRepetition(), info.getTotalRepetitions(), id)
                .isTrue();
    }
}
