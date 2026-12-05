// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class JsonPointerTest {

    @Test
    void theRootPointerIsEmpty() {
        assertThat(JsonPointer.root().value()).isEmpty();
        assertThat(JsonPointer.root().tokens()).isEmpty();
    }

    @Test
    void escapesTheSlashesOfAPath() {
        JsonPointer pointer = JsonPointer.root().append("paths").append("/orders/{id}").append("get");

        assertThat(pointer.value()).isEqualTo("/paths/~1orders~1{id}/get");
    }

    @Test
    void escapesATildeBeforeASlashSoThatBothSurvive() {
        JsonPointer pointer = JsonPointer.root().append("a~/b");

        assertThat(pointer.value()).isEqualTo("/a~0~1b");
        assertThat(pointer.tokens()).containsExactly("a~/b");
    }

    @Test
    void decodesAnEscapedTildeFollowedByADigitOneAsATildeAndAOne() {
        assertThat(new JsonPointer("/~01").tokens()).containsExactly("~1");
    }

    @Test
    void keepsAnEmptyToken() {
        assertThat(JsonPointer.root().append("").value()).isEqualTo("/");
        assertThat(new JsonPointer("/").tokens()).containsExactly("");
    }

    @Test
    void printsAsItsValue() {
        assertThat(JsonPointer.root().append("info")).hasToString("/info");
    }

    @ParameterizedTest
    @MethodSource("tokenLists")
    void anyTokensSurviveEscapingAndUnescaping(List<String> tokens) {
        assertThat(pointerTo(tokens).tokens()).isEqualTo(tokens);
    }

    @ParameterizedTest
    @MethodSource("tokenLists")
    void aPointerBuiltFromTokensIsAlwaysAValidPointer(List<String> tokens) {
        JsonPointer pointer = pointerTo(tokens);

        assertThat(new JsonPointer(pointer.value())).isEqualTo(pointer);
    }

    static Stream<List<String>> tokenLists() {
        return Stream.of(
                List.of(),
                List.of(""),
                List.of("", ""),
                List.of("/"),
                List.of("~"),
                List.of("~0"),
                List.of("~1"),
                List.of("~01"),
                List.of("~~//"),
                List.of("/~", "~/"),
                List.of("a~", "1b"),
                List.of("paths", "/orders/{id}", "get"),
                List.of(" ", "\n", "\u0000"),
                List.of("caf\u00e9", "\u65e5\u672c", "\ud83d\ude00"));
    }

    private static JsonPointer pointerTo(List<String> tokens) {
        return tokens.stream().reduce(JsonPointer.root(), JsonPointer::append, (first, second) -> first);
    }

    @Test
    void rejectsTextThatDoesNotStartWithASlash() {
        assertThatIllegalArgumentException().isThrownBy(() -> new JsonPointer("paths"));
    }
}
