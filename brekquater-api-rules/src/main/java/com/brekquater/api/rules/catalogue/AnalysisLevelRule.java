// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.AnalysisIssue;
import com.brekquater.api.rules.AnalysisLevel;
import com.brekquater.api.rules.Category;

/** Base class for the code quality rules: no problem of one level, security problems aside. */
abstract class AnalysisLevelRule extends StaticAnalysisRule {

    private final AnalysisLevel level;

    AnalysisLevelRule(AnalysisLevel level) {
        this.level = level;
    }

    @Override
    public final Category category() {
        return Category.CODE_QUALITY;
    }

    @Override
    final boolean reports(AnalysisIssue issue) {
        return !issue.security() && issue.level() == level;
    }
}
