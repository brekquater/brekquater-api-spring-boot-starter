// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

/**
 * What strict mode knows of the application it checks, beyond its OpenAPI document.
 *
 * @param contextPath the servlet context path, which the document's {@code servers} entry depends on
 * @param controllers the controller methods that serve its operations
 */
record RunningApplication(String contextPath, ControllerMethods controllers) {}
