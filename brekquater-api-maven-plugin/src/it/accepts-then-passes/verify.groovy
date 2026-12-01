// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

import groovy.json.JsonSlurper

def accepted = new JsonSlurper().parse(new File(basedir, 'brekquater-accepted.json'))
assert accepted.schemaVersion == 1
assert accepted.findings.find { it.ruleId == 'BQ-EVO-002' }.message.contains('size')
assert accepted.findings.find { it.ruleId == 'BQ-DOC-001' }.message == 'Operation has no summary or description.'

def log = new File(basedir, 'build.log').text
assert log.contains('(accepted) ')
assert log.contains('Accepted findings, which do not fail the build: ' + accepted.findings.size() + '.')
