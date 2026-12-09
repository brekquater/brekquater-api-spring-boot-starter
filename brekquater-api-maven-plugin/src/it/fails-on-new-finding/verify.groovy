// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

def log = new File(basedir, 'build.log').text
assert log.contains('MAJOR BQ-EVO-002 x2')
assert log.contains('  - GET /orders (accepted)')
assert log.contains('Findings of severity MAJOR or worse: 1 (')
