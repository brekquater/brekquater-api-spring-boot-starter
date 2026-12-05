// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.AnalysisLevel;
import com.brekquater.api.rules.Severity;

/** BQ-QUA-001: no static analysis tool reports an error. */
public final class NoStaticAnalysisError extends AnalysisLevelRule {

    public NoStaticAnalysisError() {
        super(AnalysisLevel.ERROR);
    }

    @Override
    public String id() {
        return "BQ-QUA-001";
    }

    @Override
    public Severity severity() {
        return Severity.MAJOR;
    }
}
