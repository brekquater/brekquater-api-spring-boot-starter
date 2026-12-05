// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

def log = new File(basedir, 'build.log').text
assert log.contains('(accepted) MAJOR BQ-QUA-001 at src/main/java/sample/Orders.java:12')
assert log.contains('MAJOR BQ-QUA-001 at src/main/java/sample/Orders.java:30')
assert log.contains('Findings of severity MAJOR or worse: 1.')
assert !new File(basedir, 'target/brekquater-api.sarif').text.contains('BQ-QUA')
