// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The annotation repeats springdoc's list of auto-configurations, so an upgrade of springdoc must not slip past it. */
class AutoConfigureBrekquaterApiTest {

    private static final String SPRINGDOC = "org.springdoc.";

    @Test
    void importsTheStarterAndEveryAutoConfigurationOfSpringdoc() throws IOException {
        List<String> springdoc = entries("META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports")
                .stream()
                .filter(name -> name.startsWith(SPRINGDOC))
                .toList();

        assertThat(entries("META-INF/spring/" + AutoConfigureBrekquaterApi.class.getName() + ".imports"))
                .containsAll(springdoc)
                .contains(BrekquaterApiAutoConfiguration.class.getName())
                .hasSize(springdoc.size() + 1);
    }

    private static List<String> entries(String resource) throws IOException {
        ClassLoader loader = AutoConfigureBrekquaterApiTest.class.getClassLoader();
        List<String> names = new ArrayList<>();
        for (URL url : Collections.list(loader.getResources(resource))) {
            try (var stream = url.openStream()) {
                new String(stream.readAllBytes(), StandardCharsets.UTF_8)
                        .lines()
                        .map(String::strip)
                        .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                        .forEach(names::add);
            }
        }
        return names;
    }
}
