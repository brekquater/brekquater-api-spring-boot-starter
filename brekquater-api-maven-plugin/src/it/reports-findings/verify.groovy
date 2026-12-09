// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

import groovy.json.JsonSlurper

def report = new JsonSlurper().parse(new File(basedir, 'target/brekquater-api-report.json'))
assert report.status == 'ASSESSED'
assert report.inputs.find { it.type == 'BASELINE' }.status == 'READ'
assert report.findings*.ruleId.containsAll(['BQ-DOC-001', 'BQ-DOC-009', 'BQ-EVO-001'])

def run = new JsonSlurper().parse(new File(basedir, 'target/brekquater-api.sarif')).runs[0]
assert run.results.size() == report.findings.size()
assert run.tool.driver.rules.find { it.id == 'BQ-DOC-001' }.shortDescription.text ==
        'BQ-DOC-001: Operation has a summary or description'
def summaryResult = run.results.find { it.ruleId == 'BQ-DOC-001' }
assert summaryResult.locations[0].physicalLocation.region.startLine == 5
assert summaryResult.locations[0].physicalLocation.artifactLocation.uri.endsWith('openapi.yaml')

def log = new File(basedir, 'build.log').text
assert log.contains('API assessment: score ')
assert log.contains('BQ-EVO-001')
assert log.contains('  - DELETE /orders')
assert log.contains('  fix: ')
assert !log.contains('SLF4J')
