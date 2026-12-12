// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.report;

import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.openapi.ApiDocument;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * What an accepted finding is recognised by. It leans towards telling two findings apart: a finding taken for new
 * fails the build, where someone sees it, but a new problem taken for an accepted one passes unseen.
 *
 * <p>The message is part of the key, because one finding can list several problems, and several findings can share a
 * place. A coverage finding is the exception: its message changes with every change of the percentage. A place such
 * as {@code /servers/0} names a position in a list, not a thing, so a fingerprint of what stands there is part of
 * the key too. A problem in the code is known by its file without the line, which moves with every edit above it; so
 * that a second problem like an accepted one is still new, equal keys are numbered.
 *
 * @param ruleId the rule
 * @param location where the finding is
 * @param message what it says, or empty for a coverage finding
 * @param item the fingerprint of the list items the location passes through, or empty when it passes through none
 * @param occurrence how many equal keys come before this one
 */
public record FindingKey(String ruleId, String location, String message, String item, int occurrence)
        implements Comparable<FindingKey> {

    private static final Comparator<FindingKey> ORDER = Comparator.comparing(FindingKey::ruleId)
            .thenComparing(FindingKey::location)
            .thenComparing(FindingKey::message)
            .thenComparing(FindingKey::item)
            .thenComparingInt(FindingKey::occurrence);
    private static final int FINGERPRINT_LENGTH = 16;
    private static final Pattern LINE_SUFFIX = Pattern.compile(":\\d+$");

    /** The key of the first finding with these properties. */
    public FindingKey(String ruleId, String location, String message, String item) {
        this(ruleId, location, message, item, 0);
    }

    /** Returns the key of a finding of this document. */
    public static FindingKey of(Finding finding, ApiDocument document) {
        RuleInput source = finding.evidence().source();
        String location = source == RuleInput.STATIC_ANALYSIS
                ? LINE_SUFFIX.matcher(finding.evidence().location()).replaceFirst("")
                : finding.evidence().location();
        String message = source == RuleInput.COVERAGE ? "" : finding.message();
        String item = source == RuleInput.OPENAPI
                ? fingerprint(document.listItemsAlong(new JsonPointer(location)))
                : "";
        return new FindingKey(finding.ruleId(), location, message, item);
    }

    /** Returns the keys with each repeat of an equal key numbered, so that none of them stands for another. */
    static List<FindingKey> numbered(List<FindingKey> keys) {
        Map<FindingKey, Integer> seen = new HashMap<>();
        return keys.stream().map(key -> key.at(seen.merge(key, 1, Integer::sum) - 1)).toList();
    }

    FindingKey unnumbered() {
        return at(0);
    }

    private FindingKey at(int position) {
        return new FindingKey(ruleId, location, message, item, position);
    }

    // A hash keeps the file small and keeps whatever the item holds, such as a server URL, out of it.
    private static String fingerprint(List<String> items) {
        if (items.isEmpty()) {
            return "";
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(String.join("\n", items).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, FINGERPRINT_LENGTH);
        } catch (NoSuchAlgorithmException exception) {
            // Every Java platform is required to provide SHA-256.
            throw new IllegalStateException(exception);
        }
    }

    /** Returns one short text for the whole key, which stays the same when the finding only moves to another line. */
    public String id() {
        return fingerprint(List.of(ruleId, location, message, item));
    }

    @Override
    public int compareTo(FindingKey other) {
        return ORDER.compare(this, other);
    }
}
