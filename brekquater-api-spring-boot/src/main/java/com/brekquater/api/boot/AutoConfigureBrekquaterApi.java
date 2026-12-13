// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;

/**
 * Adds springdoc and the assessment to a test slice such as {@code @WebMvcTest}, which leaves both out, so that the API
 * can be checked without starting the database and other services behind it. It needs Swagger UI on the class path, as
 * the starter brings it.
 *
 * <p>A slice also leaves out ordinary components. Import every class that shapes the OpenAPI document, such as the
 * {@code OpenAPI} bean and springdoc customizers, or the test checks a different document from the application's.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Inherited
@ImportAutoConfiguration
public @interface AutoConfigureBrekquaterApi {}
