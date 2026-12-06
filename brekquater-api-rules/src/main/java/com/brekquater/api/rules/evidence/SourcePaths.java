// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;

/**
 * Turns the file addresses in a SARIF log into paths that are safe to show. Tools write them in different ways: PMD
 * as a {@code file:} address, SpotBugs relative to a source directory, and some versions of Checkstyle as a plain
 * path of the machine.
 */
final class SourcePaths {

    private static final Pattern FILE_SCHEME = Pattern.compile("^file:/*", Pattern.CASE_INSENSITIVE);
    private static final Pattern DRIVE = Pattern.compile("^[A-Za-z]:.*");
    private static final int LONGEST_CHAIN = 10;

    private final String project;

    private SourcePaths(String project) {
        this.project = project;
    }

    static SourcePaths under(Path projectDirectory) {
        String absolute = withoutLeadingSlashes(forwardSlashes(projectDirectory.toAbsolutePath().normalize().toString()));
        // The root of the file system is empty here, and everything is below it.
        return new SourcePaths(absolute.isEmpty() || absolute.endsWith("/") ? absolute : absolute + "/");
    }

    /**
     * Returns the file an artifact location names: relative to the project when the file is inside it, only the file's
     * name when it is elsewhere on the machine, and as written when the tool gave a relative path that stays below
     * where it starts.
     *
     * @param location SARIF's {@code artifactLocation}
     * @param bases the run's {@code originalUriBaseIds}, which a relative address can refer to, and each other
     */
    String relative(JsonNode location, JsonNode bases) {
        String address = resolved(location, bases);
        return withoutClimbing(isAbsolute(address) ? withinProject(address) : decoded(forwardSlashes(address)));
    }

    // A base can be relative to a further base. The limit stops bases that name each other.
    private static String resolved(JsonNode location, JsonNode bases) {
        String address = location.path("uri").stringValue("");
        String id = location.path("uriBaseId").stringValue("");
        for (int step = 0; step < LONGEST_CHAIN && !address.isEmpty() && !isAbsolute(address); step++) {
            JsonNode base = bases.path(id);
            address = joined(base.path("uri").stringValue(""), address);
            id = base.path("uriBaseId").stringValue("");
        }
        return address;
    }

    private static String joined(String base, String address) {
        if (base.isEmpty()) {
            return address;
        }
        return base.endsWith("/") ? base + address : base + "/" + address;
    }

    // A path that climbs above where it starts would show the folders around the project.
    private static String withoutClimbing(String path) {
        int depth = 0;
        for (String segment : path.split("/")) {
            depth += change(segment);
            if (depth < 0) {
                return fileName(path);
            }
        }
        return path;
    }

    private static int change(String segment) {
        return switch (segment) {
            case ".." -> -1;
            case "", "." -> 0;
            default -> 1;
        };
    }

    private static String fileName(String path) {
        String name = path.substring(path.lastIndexOf('/') + 1);
        // ".." is a step up, not a file, and showing it would point out of the project.
        return name.equals("..") ? "" : name;
    }

    private static boolean isAbsolute(String address) {
        return FILE_SCHEME.matcher(address).find()
                || address.startsWith("/")
                || address.startsWith("\\")
                || DRIVE.matcher(address).matches();
    }

    private String withinProject(String address) {
        String path = withoutLeadingSlashes(decoded(forwardSlashes(FILE_SCHEME.matcher(address).replaceFirst(""))));
        // Windows file names ignore case, and tools differ in how they write the drive letter.
        boolean inside = path.regionMatches(DRIVE.matcher(project).matches(), 0, project, 0, project.length());
        return inside ? path.substring(project.length()) : fileName(path);
    }

    private static String forwardSlashes(String path) {
        return path.replace('\\', '/');
    }

    private static String withoutLeadingSlashes(String path) {
        return path.replaceFirst("^/+", "");
    }

    // Only percent escapes are decoded; a plus sign in a file name stays one.
    private static String decoded(String path) {
        try {
            return URLDecoder.decode(path.replace("+", "%2B"), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException notEscaped) {
            return path;
        }
    }
}
