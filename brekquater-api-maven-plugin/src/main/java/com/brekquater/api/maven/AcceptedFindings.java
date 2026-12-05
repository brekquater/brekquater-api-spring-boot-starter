// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The findings a project has accepted, as committed in {@code brekquater-accepted.json}, each known by its
 * {@link FindingKey}.
 */
final class AcceptedFindings {

    private static final int SCHEMA_VERSION = 1;
    private static final char BYTE_ORDER_MARK = '\uFEFF';
    private static final JsonMapper JSON = JsonMapper.shared();

    private final Set<FindingKey> keys;

    private AcceptedFindings(Collection<FindingKey> keys) {
        this.keys = new TreeSet<>(keys);
    }

    static AcceptedFindings of(Collection<FindingKey> keys) {
        return new AcceptedFindings(keys);
    }

    /**
     * Reads the file, or returns nothing accepted when there is none.
     *
     * @param countsRepeats whether a rule's equal entries each stand for one finding; for any other rule a repeated
     *     entry says the same as the first
     * @throws IOException when the file is there and is not a list of accepted findings
     */
    static AcceptedFindings read(Path file, Predicate<String> countsRepeats) throws IOException {
        if (!Files.exists(file)) {
            return new AcceptedFindings(List.of());
        }
        JsonNode root = tree(withoutByteOrderMark(Files.readString(file)));
        if (root.path("schemaVersion").asInt(0) != SCHEMA_VERSION || !root.path("findings").isArray()) {
            throw new IOException("It needs \"schemaVersion\": " + SCHEMA_VERSION + " and a \"findings\" list.");
        }
        List<FindingKey> read = root.path("findings")
                .valueStream()
                .map(AcceptedFindings::key)
                .flatMap(Optional::stream)
                .toList();
        if (read.size() != root.path("findings").size()) {
            throw new IOException("Every entry needs a \"ruleId\" and a \"location\".");
        }
        return new AcceptedFindings(FindingKey.numbered(read).stream()
                .map(key -> countsRepeats.test(key.ruleId()) ? key : key.unnumbered())
                .toList());
    }

    // Some Windows editors put one in front of UTF-8 text.
    private static String withoutByteOrderMark(String text) {
        return !text.isEmpty() && text.charAt(0) == BYTE_ORDER_MARK ? text.substring(1) : text;
    }

    private static JsonNode tree(String text) throws IOException {
        try {
            return JSON.readTree(text);
        } catch (JacksonException malformed) {
            throw new IOException("It is not valid JSON.", malformed);
        }
    }

    boolean covers(FindingKey key) {
        return keys.contains(key);
    }

    /** Returns how many accepted entries match none of {@code found}. */
    long unmatchedBy(Collection<FindingKey> found) {
        Set<FindingKey> present = new TreeSet<>(found);
        return keys.stream().filter(key -> !present.contains(key)).count();
    }

    int size() {
        return keys.size();
    }

    // Sorted entries and fixed line ends keep the file the same on every machine, so its diffs show real changes.
    void write(Path file) throws IOException {
        ObjectNode root = JSON.createObjectNode().put("schemaVersion", SCHEMA_VERSION);
        ArrayNode list = root.putArray("findings");
        keys.forEach(key -> writeTo(list.addObject(), key));
        String json = JSON.writerWithDefaultPrettyPrinter().writeValueAsString(root).replace("\r\n", "\n");
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.writeString(file, json + "\n", StandardCharsets.UTF_8);
    }

    private static Optional<FindingKey> key(JsonNode node) {
        String ruleId = node.path("ruleId").asString("");
        String location = node.path("location").asString("");
        // The location is empty for a problem in the code whose tool named no file, but it is always written as text.
        return ruleId.isEmpty() || !node.path("location").isString()
                ? Optional.empty()
                : Optional.of(new FindingKey(
                        ruleId, location, node.path("message").asString(""), node.path("item").asString("")));
    }

    private static void writeTo(ObjectNode node, FindingKey key) {
        node.put("ruleId", key.ruleId()).put("location", key.location());
        if (!key.message().isEmpty()) {
            node.put("message", key.message());
        }
        if (!key.item().isEmpty()) {
            node.put("item", key.item());
        }
    }
}
