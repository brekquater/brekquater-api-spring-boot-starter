// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.Severity;

/** The least serious finding that fails the build. The score never fails it. */
public enum FailOn {

    /** Findings are only reported. */
    NONE,
    /** Blocker findings fail the build. */
    BLOCKER,
    /** Major and blocker findings fail the build. */
    MAJOR,
    /** Minor, major and blocker findings fail the build. */
    MINOR;

    boolean fails(Finding finding) {
        return this != NONE && finding.severity().compareTo(Severity.valueOf(name())) <= 0;
    }
}
