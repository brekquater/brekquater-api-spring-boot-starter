// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

def log = new File(basedir, 'build.log').text
def places = log.readLines().findAll { it.contains('- src/main/java/sample/Orders.java:') }
assert places.size() == 2
assert places.find { it.contains('Orders.java:12') }.endsWith('(accepted)')
assert !places.find { it.contains('Orders.java:30') }.endsWith('(accepted)')
assert log.contains('MAJOR BQ-QUA-001')
assert log.contains('Findings of severity MAJOR or worse: 1 (BQ-QUA-001 x1)')
assert !new File(basedir, 'target/brekquater-api.sarif').text.contains('BQ-QUA')
