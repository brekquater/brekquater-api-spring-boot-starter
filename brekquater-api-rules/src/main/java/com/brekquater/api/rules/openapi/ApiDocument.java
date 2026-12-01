// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import com.brekquater.api.rules.ApiChanges;
import com.brekquater.api.rules.OpenApiContext;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.core.util.Json31;
import io.swagger.v3.oas.models.OpenAPI;
import java.io.InputStream;
import java.util.Optional;
import java.util.function.Consumer;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * An OpenAPI document that has been read (Adapter pattern), so that code outside this package can assess and compare
 * documents without touching swagger-core.
 */
public final class ApiDocument {

    /** The size above which a file is not read: real ones are far smaller, so a larger one is a stray. */
    public static final int MAXIMUM_BYTES = 50 * 1024 * 1024;

    private static final String OPENAPI_3_0 = "3.0";

    private final OpenAPI model;

    private ApiDocument(OpenAPI model) {
        this.model = model;
    }

    /**
     * Reads the JSON that springdoc writes, with the swagger-core mapper springdoc wrote it with. The result is a
     * copy, so rules can never change the document Swagger UI shows.
     *
     * @param json the document
     * @param warnings is told why, when the document cannot be read
     * @return the document, or empty when it cannot be read
     */
    public static Optional<ApiDocument> fromJson(String json, Consumer<String> warnings) {
        try {
            OpenAPI model = mapperFor(json).readValue(json, OpenAPI.class);
            return Optional.ofNullable(model).map(ApiDocument::new);
        } catch (JacksonException exception) {
            warnings.accept("The OpenAPI document could not be read (" + exception.getClass().getName()
                    + "), so the API is reported as not assessed.");
            return Optional.empty();
        }
    }

    /**
     * Reads a document a user wrote or committed, in JSON or YAML.
     *
     * @param input the content of the file
     * @return the document
     * @throws com.brekquater.api.rules.evidence.UnreadableReportException saying why the content was not used
     */
    public static ApiDocument read(InputStream input) {
        return new ApiDocument(BaselineDocumentReader.read(input));
    }

    /** Returns what the rules see of this document. */
    public OpenApiContext context() {
        return new SwaggerOpenApiContext(model);
    }

    /** Returns the changes from {@code baseline}, an earlier release of this API, to this document. */
    public ApiChanges changesSince(ApiDocument baseline) {
        return SwaggerApiChanges.between(baseline.model, model);
    }

    // OpenAPI 3.0 and 3.1 schemas differ, and swagger-core has one mapper for each.
    private static ObjectMapper mapperFor(String json) {
        String version = Json.mapper().readTree(json).path("openapi").asString();
        return version.startsWith(OPENAPI_3_0) ? Json.mapper() : Json31.mapper();
    }
}
