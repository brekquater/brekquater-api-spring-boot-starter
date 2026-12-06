// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import java.util.regex.Pattern;

/**
 * The paths the panel may be served under. The address is written into JavaScript, so only characters that need no
 * escaping there are accepted: a path that starts with a slash, has no empty segment, and uses letters, digits and
 * {@code . _ ~ -}. Plain checks follow one character class, because a repeating group can overflow the regex
 * engine's stack on a long value.
 */
final class SafePanelPath {

    private static final Pattern CHARACTERS = Pattern.compile("/[A-Za-z0-9._~/-]*");

    private SafePanelPath() {}

    static boolean accepts(String path) {
        return CHARACTERS.matcher(path).matches() && !path.endsWith("/") && !path.contains("//");
    }
}
