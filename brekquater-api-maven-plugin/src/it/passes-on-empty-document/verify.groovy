// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

def log = new File(basedir, 'build.log').text
assert log.contains('The OpenAPI document has no operations')
assert !log.contains('The check is incomplete')
