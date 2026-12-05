// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.Severity;

/** BQ-SEC-020: no static analysis tool reports a security note or low score. */
public final class NoInformationalSecurityResult extends SecurityResultRule {

    /** Creates the rule. */
    public NoInformationalSecurityResult() {
        super(Severity.INFO);
    }

    @Override
    public String id() {
        return "BQ-SEC-020";
    }
}
