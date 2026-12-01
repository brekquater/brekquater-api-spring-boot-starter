// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

def target = new File(basedir, 'target')
target.mkdirs()
new File(target, 'openapi.json').text = '''{"openapi": "3.1.0", "info": {"title": "Orders API", "version": "1.0.0"},
 "paths": {"/orders": {"get": {"responses": {"200": {"description": "OK"}}}}}}'''
return true
