// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SafePanelPathTest {

    @ParameterizedTest
    @ValueSource(strings = {"/brekquater/api", "/a", "/a.b_c~d-e/f"})
    void acceptsPathsOfNamedSegments(String path) {
        assertThat(SafePanelPath.accepts(path)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/", "a", "/a/", "//a", "/a//b", "/a b", "/a?x=1", "/a\"b", "/a;b"})
    void rejectsEmptySegmentsAndCharactersThatNeedEscaping(String path) {
        assertThat(SafePanelPath.accepts(path)).isFalse();
    }

    @Test
    void doesNotOverflowTheStackOnAVeryLongPath() {
        assertThat(SafePanelPath.accepts("/a".repeat(200_000))).isTrue();
    }
}
