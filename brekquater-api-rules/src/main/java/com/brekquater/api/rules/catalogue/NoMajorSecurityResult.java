// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.Severity;

/** BQ-SEC-018: no static analysis tool reports a major security problem. */
public final class NoMajorSecurityResult extends SecurityResultRule {

    /** Creates the rule. */
    public NoMajorSecurityResult() {
        super(Severity.MAJOR);
    }

    @Override
    public String id() {
        return "BQ-SEC-018";
    }
}
