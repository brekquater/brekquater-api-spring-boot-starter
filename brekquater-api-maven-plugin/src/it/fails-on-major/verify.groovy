// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

import groovy.json.JsonSlurper

def report = new JsonSlurper().parse(new File(basedir, 'target/brekquater-api-report.json'))
assert report.findings.find { it.ruleId == 'BQ-ERR-001' }.severity == 'MAJOR'
assert !report.findings*.ruleId.contains('BQ-DOC-001')
assert new File(basedir, 'build.log').text.contains('Findings of severity MAJOR or worse: ')
