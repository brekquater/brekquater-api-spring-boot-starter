// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

import groovy.json.JsonSlurper

def report = new JsonSlurper().parse(new File(basedir, 'target/brekquater-api-report.json'))
assert report.status == 'ASSESSED'
assert report.inputs.find { it.type == 'BASELINE' }.status == 'READ'
assert report.findings*.ruleId.containsAll(['BQ-DOC-001', 'BQ-DOC-009', 'BQ-EVO-001'])

def log = new File(basedir, 'build.log').text
assert log.contains('API assessment: score ')
assert log.contains('BQ-EVO-001 at /paths/~1orders/delete')
assert !log.contains('SLF4J')
