// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.ApiPath;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.HttpMethod;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.Severity;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * BQ-DES-003: a {@code POST} on a collection documents that it creates ({@code 201}) or accepts ({@code 202}). A
 * path is a collection when the API also has its items, as {@code /orders} with {@code /orders/{id}}; other posts,
 * such as {@code /login}, are actions and are not checked.
 */
public final class CollectionPostDocuments201 extends DocumentedStatusRule {

    private static final Explanation MISSING = new Explanation(
            "POST on a collection documents neither 201 nor 202.",
            "Add @ResponseStatus(HttpStatus.CREATED) to the method. springdoc documents "
                    + "ResponseEntity.created(...) as 200 without it.");

    private static final Pattern ONE_PARAMETER = Pattern.compile("/\\{[^/}]+}");

    /** Creates the rule. */
    public CollectionPostDocuments201() {
        super(Set.of("201", "202", "2XX"), MISSING);
    }

    @Override
    public String id() {
        return "BQ-DES-003";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.DESIGN;
    }

    @Override
    boolean appliesTo(ApiOperation operation, OpenApiContext document) {
        return operation.method() == HttpMethod.POST && hasItems(operation.path(), document);
    }

    private static boolean hasItems(String collection, OpenApiContext document) {
        return document.paths().stream()
                .map(ApiPath::path)
                .filter(path -> path.startsWith(collection))
                .anyMatch(path -> ONE_PARAMETER.matcher(path.substring(collection.length())).matches());
    }
}
