// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.AnalysisLevel;
import com.brekquater.api.rules.Severity;

/** BQ-QUA-003: no static analysis tool reports a note. */
public final class NoStaticAnalysisNote extends AnalysisLevelRule {

    public NoStaticAnalysisNote() {
        super(AnalysisLevel.NOTE);
    }

    @Override
    public String id() {
        return "BQ-QUA-003";
    }

    @Override
    public Severity severity() {
        return Severity.INFO;
    }
}
