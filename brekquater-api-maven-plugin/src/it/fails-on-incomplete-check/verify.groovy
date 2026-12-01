// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

def log = new File(basedir, 'build.log').text
assert log.contains('The check is incomplete')
assert log.contains('no-such-scan.json, which does not exist')
assert log.contains('openapi-baseline.json could not be used')
assert log.contains('Findings of that severity or worse: 0.')
