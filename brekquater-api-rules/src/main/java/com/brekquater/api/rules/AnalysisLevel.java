// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

/** How serious a static analysis tool said a problem is, from most to least serious. These are SARIF's levels. */
public enum AnalysisLevel {
    ERROR,
    WARNING,
    NOTE
}
