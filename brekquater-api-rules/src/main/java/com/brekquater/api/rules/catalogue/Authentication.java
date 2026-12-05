// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiSecurityRequirement;
import com.brekquater.api.rules.OpenApiContext;
import java.util.List;

/** Whether an operation needs authentication, decided once for every rule that asks. */
final class Authentication {

    private Authentication() {}

    /**
     * Returns whether callers must authenticate: the operation's own security, or else the document's, names at
     * least one requirement and none that lets anonymous callers in.
     */
    static boolean isRequired(ApiOperation operation, OpenApiContext document) {
        List<ApiSecurityRequirement> effective = operation.declaredSecurity().orElse(document.rootSecurity());
        return !effective.isEmpty()
                && effective.stream().noneMatch(ApiSecurityRequirement::allowsAnonymousAccess);
    }
}
