// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

assert !new File(basedir, 'brekquater-accepted.json').exists()
assert new File(basedir, 'build.log').text.contains('Nothing was written, because the assessment is incomplete')
