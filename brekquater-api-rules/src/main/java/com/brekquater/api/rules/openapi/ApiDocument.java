// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.openapi;

import com.brekquater.api.rules.ApiChanges;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.core.util.Json31;
import io.swagger.v3.oas.models.OpenAPI;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.JsonNodeFeature;

/**
 * An OpenAPI document that has been read (Adapter pattern), so that code outside this package can assess and compare
 * documents without touching swagger-core.
 */
public final class ApiDocument {

    /** The size above which a file is not read: real ones are far smaller, so a larger one is a stray. */
    public static final int MAXIMUM_BYTES = 50 * 1024 * 1024;

    private static final String OPENAPI_3_0 = "3.0";

    private final OpenAPI model;
    private final WrittenValues written;
    // Written out once, when first asked for; most uses of a document never need it.
    private volatile JsonNode tree;

    private ApiDocument(OpenAPI model, WrittenValues written) {
        this.model = model;
        this.written = written;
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
            String version = Json.mapper().readTree(json).path("openapi").asString("");
            OpenAPI model = mapperFor(version).readValue(json, OpenAPI.class);
            return Optional.ofNullable(model).map(springdoc -> new ApiDocument(springdoc, WrittenValues.NONE));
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
        BaselineDocumentReader.Read read = BaselineDocumentReader.read(input);
        return new ApiDocument(read.model(), read.written());
    }

    /** Returns what the rules see of this document. */
    public OpenApiContext context() {
        return new SwaggerOpenApiContext(model, written);
    }

    /** Returns the changes from {@code baseline}, an earlier release of this API, to this document. */
    public ApiChanges changesSince(ApiDocument baseline) {
        return SwaggerApiChanges.between(baseline.model, model);
    }

    /**
     * Returns what stands at each list position that {@code location} passes through, outermost first, as JSON with
     * sorted member names. A pointer such as {@code /servers/0} names a position, so only the content there tells
     * whether it is still the same server.
     *
     * @param location a place in this document
     * @return one entry for each list item on the way; empty when the pointer passes through no list or leads nowhere
     */
    public List<String> listItemsAlong(JsonPointer location) {
        List<String> items = new ArrayList<>();
        JsonNode node = tree();
        for (String token : location.tokens()) {
            boolean position = node.isArray();
            node = position ? node.path(WrittenValues.index(token)) : node.path(token);
            if (position && !node.isMissingNode()) {
                items.add(canonical(node));
            }
        }
        return List.copyOf(items);
    }

    private JsonNode tree() {
        if (tree == null) {
            tree = mapperFor(model.getOpenapi()).valueToTree(model);
        }
        return tree;
    }

    private static String canonical(JsonNode node) {
        return JsonValues.MAPPER.writer().with(JsonNodeFeature.WRITE_PROPERTIES_SORTED).writeValueAsString(node);
    }

    // OpenAPI 3.0 and 3.1 schemas differ, and swagger-core has one mapper for each.
    private static ObjectMapper mapperFor(String version) {
        return version != null && version.startsWith(OPENAPI_3_0) ? Json.mapper() : Json31.mapper();
    }
}
