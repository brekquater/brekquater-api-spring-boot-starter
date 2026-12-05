// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.maven;

import com.brekquater.api.rules.Finding;
import com.brekquater.api.rules.RuleInput;
import com.brekquater.api.rules.openapi.ApiDocument;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The key of each finding of one assessment. Findings are told apart by identity, because two problems a tool reports
 * on the same line with the same words are equal, and still two. Only problems in the code are counted that way: for
 * every other input, one accepted entry covers every finding with its key.
 */
final class FindingKeys {

    private final Map<Finding, FindingKey> keys;

    private FindingKeys(Map<Finding, FindingKey> keys) {
        this.keys = keys;
    }

    static FindingKeys of(List<Finding> findings, ApiDocument document) {
        Map<Finding, FindingKey> keys = new IdentityHashMap<>();
        findings.forEach(finding -> keys.put(finding, FindingKey.of(finding, document)));
        List<Finding> inCode = findings.stream()
                .filter(finding -> finding.evidence().source() == RuleInput.STATIC_ANALYSIS)
                .toList();
        List<FindingKey> counted = FindingKey.numbered(inCode.stream().map(keys::get).toList());
        for (int index = 0; index < inCode.size(); index++) {
            keys.put(inCode.get(index), counted.get(index));
        }
        return new FindingKeys(keys);
    }

    FindingKey of(Finding finding) {
        return keys.get(finding);
    }
}
