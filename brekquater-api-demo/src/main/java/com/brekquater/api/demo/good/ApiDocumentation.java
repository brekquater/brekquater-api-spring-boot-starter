// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.demo.good;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Describes the API as a whole: its name, purpose, owner and how callers authenticate. The demo documents bearer
 * authentication but does not enforce it, to stay small; a real service would also configure Spring Security.
 */
@Profile("good")
@Configuration(proxyBeanMethods = false)
class ApiDocumentation {

    private static final String BEARER = "bearer";
    private static final String UNAUTHORIZED = "401";
    private static final String TOO_MANY_REQUESTS = "429";
    private static final String RETRY_AFTER = "Retry-After";

    @Bean
    OpenAPI ordersApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Orders API")
                        .version("1.0.0")
                        .description("Places, finds and cancels customer orders.")
                        .contact(new Contact().name("Orders team").email("orders@example.com")))
                .components(new Components().addSecuritySchemes(
                        BEARER, new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme(BEARER)))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    // Added here and not with @ApiResponse, which would replace the 200 springdoc documents by default (BQ-ERR-003).
    // The demo documents both answers and enforces neither; a real service limits request rates, often in a gateway.
    @Bean
    OpenApiCustomizer documentsRefusals() {
        return document -> document.getPaths().values().stream()
                .flatMap(path -> path.readOperations().stream())
                .forEach(operation -> {
                    operation.getResponses().computeIfAbsent(UNAUTHORIZED, code -> refusal("No valid credential was sent"));
                    operation.getResponses().computeIfAbsent(TOO_MANY_REQUESTS, code -> tooManyRequests());
                });
    }

    private static ApiResponse tooManyRequests() {
        return refusal("Too many requests").addHeaderObject(RETRY_AFTER, new Header().schema(new IntegerSchema()));
    }

    private static ApiResponse refusal(String description) {
        return new ApiResponse().description(description);
    }
}
