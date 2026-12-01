// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.openapi.ApiDocument;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.snakeyaml.engine.v2.api.LoadSettings;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.core.ObjectReadContext;
import tools.jackson.core.TokenStreamFactory;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.dataformat.yaml.YAMLFactory;

/**
 * The line each place of an OpenAPI file starts on. The model the rules read keeps no positions, so the file is read
 * a second time, token by token. A member starts on the line of its name.
 */
final class DocumentLines {

    private static final int FIRST_LINE = 1;

    private final Map<String, Integer> lines;

    private DocumentLines(Map<String, Integer> lines) {
        this.lines = lines;
    }

    /**
     * Reads a JSON or YAML file that has already been read as an OpenAPI document. Line numbers only help a reader, so
     * a file they cannot be found in costs a warning, not the build.
     *
     * @param file the document
     * @param warnings is told when the lines could not all be found
     */
    static DocumentLines of(Path file, Consumer<String> warnings) throws IOException {
        // Decoded as the assessment decodes it: a byte that is not UTF-8 is replaced, where readString would throw.
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        String content = text.startsWith("\uFEFF") ? text.substring(1) : text;
        Map<String, Integer> lines = new HashMap<>();
        try (JsonParser parser = factoryFor(content).createParser(ObjectReadContext.empty(), content)) {
            for (JsonToken token = parser.nextToken(); token != null; token = parser.nextToken()) {
                record(lines, parser, token);
            }
        } catch (JacksonException exception) {
            warnings.accept("Some line numbers in " + file.getFileName() + " could not be found ("
                    + exception.getClass().getName() + "), so SARIF places those findings on a line above, or line 1.");
        }
        return new DocumentLines(lines);
    }

    /**
     * Returns the line of {@code location}, or of the closest place above it that the file has, because a finding can
     * be about something that is missing.
     */
    int lineOf(String location) {
        List<String> tokens = new JsonPointer(location).tokens();
        for (int length = tokens.size(); length > 0; length--) {
            Integer line = lines.get(pointer(tokens.subList(0, length)).value());
            if (line != null) {
                return line;
            }
        }
        return FIRST_LINE;
    }

    private static JsonPointer pointer(List<String> tokens) {
        JsonPointer pointer = JsonPointer.root();
        for (String token : tokens) {
            pointer = pointer.append(token);
        }
        return pointer;
    }

    // The name of a member comes before its value, so the first line recorded for a place is the one it starts on.
    private static void record(Map<String, Integer> lines, JsonParser parser, JsonToken token) {
        if (token == JsonToken.END_OBJECT || token == JsonToken.END_ARRAY) {
            return;
        }
        lines.putIfAbsent(
                parser.streamReadContext().pathAsPointer().toString(),
                parser.currentTokenLocation().getLineNr());
    }

    private static TokenStreamFactory factoryFor(String content) {
        if (content.stripLeading().startsWith("{")) {
            return new JsonFactory();
        }
        // The same limit as reading the document; SnakeYAML's own is far smaller.
        return YAMLFactory.builder()
                .loadSettings(LoadSettings.builder().setCodePointLimit(ApiDocument.MAXIMUM_BYTES).build())
                .build();
    }
}
