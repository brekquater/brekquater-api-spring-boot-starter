// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.Severity;

/** BQ-SEC-019: no static analysis tool reports a security problem of medium score. */
public final class NoMinorSecurityResult extends SecurityResultRule {

    /** Creates the rule. */
    public NoMinorSecurityResult() {
        super(Severity.MINOR);
    }

    @Override
    public String id() {
        return "BQ-SEC-019";
    }
}
