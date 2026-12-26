// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/**
 * Decides who may see the assessment. An explicit {@code brekquater.api.panel.mode} always wins. Without one, the
 * assessment is public on a developer machine, recognised by the {@code local} profile, and disabled everywhere
 * else, so a deployed service never exposes its API surface by accident. The {@code dev} profile does not count,
 * because many teams deploy an environment with that name.
 */
final class PanelExposure {

    static final String MODE_PROPERTY = "brekquater.api.panel.mode";

    private static final Profiles DEVELOPER_MACHINE = Profiles.of("local");

    private PanelExposure() {}

    static PanelMode modeIn(Environment environment) {
        return Binder.get(environment)
                .bind(MODE_PROPERTY, PanelMode.class)
                .orElseGet(() -> defaultModeIn(environment));
    }

    static boolean isDeveloperMachine(Environment environment) {
        return environment.acceptsProfiles(DEVELOPER_MACHINE);
    }

    /** Whether nobody chose a mode and the assessment is therefore off, which a developer may not expect. */
    static boolean isOffByDefaultIn(Environment environment) {
        return !environment.containsProperty(MODE_PROPERTY) && modeIn(environment) == PanelMode.DISABLED;
    }

    private static PanelMode defaultModeIn(Environment environment) {
        return isDeveloperMachine(environment) ? PanelMode.PUBLIC : PanelMode.DISABLED;
    }
}
