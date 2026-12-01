// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

def log = new File(basedir, 'build.log').text
assert log.contains('(accepted) MAJOR BQ-EVO-002')
assert log.contains('Findings of severity MAJOR or worse: 1.')
