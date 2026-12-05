// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.AnalysisLevel;
import com.brekquater.api.rules.Severity;

/** BQ-QUA-002: no static analysis tool reports a warning. */
public final class NoStaticAnalysisWarning extends AnalysisLevelRule {

    public NoStaticAnalysisWarning() {
        super(AnalysisLevel.WARNING);
    }

    @Override
    public String id() {
        return "BQ-QUA-002";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }
}
