// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.report;

import com.brekquater.api.rules.Evidence;
import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Severity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Findings grouped by the fix they share, written as the lines a build or a failed startup prints. A developer, or an agent the developer
 * asks to fix them, needs each fix once and then only where to apply it, so the page of a rule is not repeated for
 * every operation, and a place is written as {@code GET /orders} rather than as a JSON Pointer.
 *
 * <p>Locations and messages can quote the project's own files, so each is cut to one line of bounded length.
 */
public final class FindingGroups {

    private static final int MOST_PLACES = 25;
    private static final int MOST_QUOTED_CHARACTERS = 160;
    private static final int MOST_FIX_CHARACTERS = 400;
    private static final String ELLIPSIS = "…";
    private static final String INDENT = "  ";
    private static final Pattern OPERATION =
            Pattern.compile("/paths/([^/]+)/(get|put|post|delete|patch|head|options|trace)(/.*)?");
    private static final Pattern PATH = Pattern.compile("/paths/([^/]+)");
    private static final Pattern PARAMETER = Pattern.compile("(/parameters/\\d+)(/.*)?");
    private static final String PARAMETER_SCHEMA = "/schema";

    /** The findings that have one fix; the first stands for the rest. */
    public record Group(Finding first, List<Finding> findings) {}

    private record SharedFix(String ruleId, Severity severity, String remediation) {}

    private FindingGroups() {}

    public static List<Group> of(List<Finding> findings) {
        Map<SharedFix, List<Finding>> grouped = new LinkedHashMap<>();
        for (Finding finding : findings) {
            SharedFix fix = new SharedFix(finding.ruleId(), finding.severity(), finding.remediation());
            grouped.computeIfAbsent(fix, key -> new ArrayList<>()).add(finding);
        }
        return grouped.values().stream().map(group -> new Group(group.get(0), group)).toList();
    }

    /**
     * Returns the lines of one group: what is wrong, the fix, the rule's page, then each place.
     *
     * @param accepted tells whether a finding was accepted, which the place of that finding says
     * @param names the controller method behind each operation, written after its place
     */
    public static List<String> lines(Group group, Predicate<Finding> accepted, OperationNames names) {
        Finding first = group.first();
        List<String> lines = new ArrayList<>();
        lines.add(first.severity() + " " + first.ruleId() + count(group) + ": " + oneLine(first.message(), MOST_QUOTED_CHARACTERS));
        lines.add(INDENT + "fix: " + oneLine(first.remediation(), MOST_FIX_CHARACTERS));
        lines.add(INDENT + "doc: " + first.docUrl());
        group.findings().stream().limit(MOST_PLACES).forEach(finding -> lines.add(placeLine(finding, group, accepted, names)));
        if (group.findings().size() > MOST_PLACES) {
            lines.add(INDENT + "- and " + (group.findings().size() - MOST_PLACES) + " more, in the full assessment");
        }
        return lines;
    }

    private static String count(Group group) {
        return group.findings().size() > 1 ? " x" + group.findings().size() : "";
    }

    // A finding whose message differs from the group's keeps it, so that grouping loses nothing.
    private static String placeLine(Finding finding, Group group, Predicate<Finding> accepted, OperationNames names) {
        String own = finding.message().equals(group.first().message())
                ? ""
                : ": " + oneLine(finding.message(), MOST_QUOTED_CHARACTERS);
        String mark = accepted.test(finding) ? " (accepted)" : "";
        return INDENT + "- " + place(finding.evidence(), names) + own + mark;
    }

    /**
     * Returns where a finding is: {@code GET /orders (listOrders)} for an operation, with the name of its controller
     * method when the document gives one, and the evidence as written for the rest.
     */
    public static String place(Evidence evidence, OperationNames names) {
        String location = oneLine(evidence.location(), MOST_QUOTED_CHARACTERS);
        Matcher operation = OPERATION.matcher(location);
        if (operation.matches()) {
            String within = location.substring(0, operation.start(3) < 0 ? location.length() : operation.start(3));
            return operation(operation, names) + inside(operation.group(3), within, names);
        }
        Matcher path = PATH.matcher(location);
        return path.matches() ? "path " + path(path.group(1)) : location;
    }

    private static String operation(Matcher operation, OperationNames names) {
        String method = operation.group(2).toUpperCase(Locale.ROOT);
        String path = path(operation.group(1));
        String name = names.of(method, path).map(id -> " (" + oneLine(id, MOST_QUOTED_CHARACTERS) + ")").orElse("");
        return method + " " + path + name;
    }

    private static String inside(String rest, String operation, OperationNames names) {
        if (rest == null) {
            return "";
        }
        Matcher parameter = PARAMETER.matcher(rest);
        Optional<String> name = parameter.matches()
                ? names.parameterAt(operation + parameter.group(1))
                : Optional.empty();
        return name.map(found -> " at parameter " + oneLine(found, MOST_QUOTED_CHARACTERS) + within(parameter.group(2)))
                .orElse(" at " + rest.substring(1));
    }

    // The schema of a parameter is what a reader means by the parameter, so it needs no words of its own.
    private static String within(String rest) {
        return rest == null || rest.equals(PARAMETER_SCHEMA) ? "" : ", " + rest.substring(1);
    }

    // JSON Pointer escapes a slash as ~1 and a tilde as ~0.
    private static String path(String escaped) {
        return escaped.replace("~1", "/").replace("~0", "~");
    }

    // One line, no control characters, and a bounded length, whatever the quoted text holds.
    private static String oneLine(String text, int maxLength) {
        String flat = text.replaceAll("\\p{Cntrl}+|\\s+", " ").strip();
        if (flat.codePointCount(0, flat.length()) <= maxLength) {
            return flat;
        }
        return flat.substring(0, flat.offsetByCodePoints(0, maxLength)) + ELLIPSIS;
    }
}
