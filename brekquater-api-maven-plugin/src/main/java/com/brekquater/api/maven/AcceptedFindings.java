// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleInput;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The findings a project has accepted, as committed in {@code brekquater-accepted.json}. A finding is known by its
 * rule and by where it is, so that rewording its message does not bring it back. Vulnerability and breaking-change
 * findings also need the same message: several of them share a place, one package or one operation, and only the
 * message tells which vulnerability or which change was accepted.
 */
final class AcceptedFindings {

    private static final int SCHEMA_VERSION = 1;
    private static final Set<RuleInput> NAMED_BY_MESSAGE = Set.of(RuleInput.VULNERABILITIES, RuleInput.BASELINE);
    private static final JsonMapper JSON = JsonMapper.shared();

    private final Set<Entry> entries;

    private AcceptedFindings(Collection<Entry> entries) {
        this.entries = new TreeSet<>(entries);
    }

    static AcceptedFindings of(List<Finding> findings) {
        return new AcceptedFindings(findings.stream().map(Entry::of).toList());
    }

    /**
     * Reads the file, or returns nothing accepted when there is none.
     *
     * @throws IOException when the file is there and is not a list of accepted findings
     */
    static AcceptedFindings read(Path file) throws IOException {
        if (!Files.exists(file)) {
            return new AcceptedFindings(List.of());
        }
        JsonNode root = tree(Files.readString(file));
        if (root.path("schemaVersion").asInt(0) != SCHEMA_VERSION || !root.path("findings").isArray()) {
            throw new IOException("It needs \"schemaVersion\": " + SCHEMA_VERSION + " and a \"findings\" list.");
        }
        List<Entry> read = root.path("findings").valueStream().map(Entry::read).flatMap(Optional::stream).toList();
        if (read.size() != root.path("findings").size()) {
            throw new IOException("Every entry needs a \"ruleId\" and a \"location\".");
        }
        return new AcceptedFindings(read);
    }

    private static JsonNode tree(String text) throws IOException {
        try {
            return JSON.readTree(text);
        } catch (JacksonException malformed) {
            throw new IOException("It is not valid JSON.", malformed);
        }
    }

    boolean covers(Finding finding) {
        return entries.contains(Entry.of(finding));
    }

    /** Returns how many accepted entries match none of {@code findings}. */
    long unmatchedBy(List<Finding> findings) {
        Set<Entry> found = new TreeSet<>(of(findings).entries);
        return entries.stream().filter(entry -> !found.contains(entry)).count();
    }

    int size() {
        return entries.size();
    }

    // Sorted entries and fixed line ends keep the file the same on every machine, so its diffs show real changes.
    void write(Path file) throws IOException {
        ObjectNode root = JSON.createObjectNode().put("schemaVersion", SCHEMA_VERSION);
        ArrayNode list = root.putArray("findings");
        entries.forEach(entry -> entry.writeTo(list.addObject()));
        String json = JSON.writerWithDefaultPrettyPrinter().writeValueAsString(root).replace("\r\n", "\n");
        Files.writeString(file, json + "\n", StandardCharsets.UTF_8);
    }

    /** One accepted finding; the message is empty for those known by rule and place alone. */
    private record Entry(String ruleId, String location, String message) implements Comparable<Entry> {

        private static final Comparator<Entry> ORDER = Comparator.comparing(Entry::ruleId)
                .thenComparing(Entry::location)
                .thenComparing(Entry::message);

        static Entry of(Finding finding) {
            String message = NAMED_BY_MESSAGE.contains(finding.evidence().source()) ? finding.message() : "";
            return new Entry(finding.ruleId(), finding.evidence().location(), message);
        }

        static Optional<Entry> read(JsonNode node) {
            String ruleId = node.path("ruleId").asString("");
            String location = node.path("location").asString("");
            return ruleId.isEmpty() || location.isEmpty()
                    ? Optional.empty()
                    : Optional.of(new Entry(ruleId, location, node.path("message").asString("")));
        }

        void writeTo(ObjectNode node) {
            node.put("ruleId", ruleId).put("location", location);
            if (!message.isEmpty()) {
                node.put("message", message);
            }
        }

        @Override
        public int compareTo(Entry other) {
            return ORDER.compare(this, other);
        }
    }
}
