// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import java.util.ArrayList;
import java.util.List;
import org.apache.maven.plugin.logging.SystemStreamLog;

/** A log that keeps what a goal prints at the levels it uses, so a test can read it back. */
final class RecordedLog extends SystemStreamLog {

    private final List<String> infos = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    @Override
    public void info(CharSequence message) {
        infos.add(message.toString());
    }

    @Override
    public void warn(CharSequence message) {
        warnings.add(message.toString());
    }

    List<String> infos() {
        return infos;
    }

    List<String> warnings() {
        return warnings;
    }
}
