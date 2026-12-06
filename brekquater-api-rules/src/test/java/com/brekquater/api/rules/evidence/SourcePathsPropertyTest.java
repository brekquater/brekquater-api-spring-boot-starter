// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import java.nio.file.Path;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** A SARIF address is written by someone else's tool, so no address may make the path shown climb out of the project. */
class SourcePathsPropertyTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final SourcePaths PATHS = SourcePaths.under(Path.of("project").toAbsolutePath());
    private static final JsonNode NO_BASES = JSON.createObjectNode();

    @Provide
    Arbitrary<String> addresses() {
        return Arbitraries.strings().withChars("abcxyz./\\:%+~ 019").ofMaxLength(40);
    }

    private static String shown(String address) {
        JsonNode location = JSON.createObjectNode().put("uri", address);
        return PATHS.relative(location, NO_BASES);
    }

    @Property
    boolean theShownPathIsNeverAbsolute(@ForAll("addresses") String address) {
        String path = shown(address);
        return !path.startsWith("/") && !path.startsWith("\\");
    }

    @Property
    boolean theShownPathNeverClimbsAboveItsStart(@ForAll("addresses") String address) {
        int depth = 0;
        for (String segment : shown(address).split("/")) {
            depth += segment.equals("..") ? -1 : segment.isEmpty() || segment.equals(".") ? 0 : 1;
            if (depth < 0) {
                return false;
            }
        }
        return true;
    }
}
