// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.catalogue;

import com.brekquater.api.rules.ApiLiteral;
import com.brekquater.api.rules.ApiSchemaNode;
import com.brekquater.api.rules.Category;
import com.brekquater.api.rules.Explanation;
import com.brekquater.api.rules.JsonPointer;
import com.brekquater.api.rules.OpenApiContext;
import com.brekquater.api.rules.OpenApiRule;
import com.brekquater.api.rules.Severity;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * BQ-NAM-010: the string values of enums are written in one style, which the most common one decides. Values that
 * are one lowercase or one uppercase word, such as {@code open} or {@code RED}, fit every style and are not read.
 */
public final class EnumValuesShareCasing extends OpenApiRule<ApiSchemaNode> {

    private static final String UPPER_SNAKE = "UPPER_SNAKE_CASE";
    private static final Pattern UPPER_SNAKE_SHAPE = Pattern.compile("[A-Z][A-Z0-9]*(_[A-Z0-9]+)+");
    private static final Pattern UPPER_WORD = Pattern.compile("[A-Z][A-Z0-9]*");
    private static final String STRING = "string";

    @Override
    public String id() {
        return "BQ-NAM-010";
    }

    @Override
    public Severity severity() {
        return Severity.MINOR;
    }

    @Override
    public Category category() {
        return Category.NAMING;
    }

    @Override
    protected List<ApiSchemaNode> targets(OpenApiContext document) {
        return document.schemas().stream().filter(schema -> !styledValues(schema).isEmpty()).toList();
    }

    @Override
    protected JsonPointer locate(ApiSchemaNode target) {
        return target.pointer();
    }

    @Override
    protected Optional<Explanation> check(ApiSchemaNode target, OpenApiContext document) {
        String common = mostCommon(document);
        List<String> others = styledValues(target).stream()
                .filter(value -> !styleOf(value).orElseThrow().equals(common))
                .toList();
        return others.isEmpty() ? Optional.empty() : Optional.of(explain(others, common));
    }

    private static String mostCommon(OpenApiContext document) {
        Map<String, Integer> counts = new HashMap<>();
        document.schemas().stream()
                .flatMap(schema -> styledValues(schema).stream())
                .forEach(value -> counts.merge(styleOf(value).orElseThrow(), 1, Integer::sum));
        return counts.entrySet().stream()
                .max(Comparator.comparing(Map.Entry<String, Integer>::getValue)
                        .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))
                .orElseThrow()
                .getKey();
    }

    private static List<String> styledValues(ApiSchemaNode schema) {
        return schema.shape().enumValues().stream()
                .filter(value -> STRING.equals(value.type()))
                .map(EnumValuesShareCasing::text)
                .filter(value -> styleOf(value).isPresent())
                .toList();
    }

    private static String text(ApiLiteral literal) {
        String json = literal.json();
        return json.substring(1, json.length() - 1);
    }

    private static Optional<String> styleOf(String value) {
        if (UPPER_WORD.matcher(value).matches()) {
            return Optional.empty();
        }
        if (UPPER_SNAKE_SHAPE.matcher(value).matches()) {
            return Optional.of(UPPER_SNAKE);
        }
        return CaseStyle.of(value).filter(style -> style != CaseStyle.MIXED).map(CaseStyle::label);
    }

    private static Explanation explain(List<String> values, String common) {
        String style = styleOf(values.get(0)).orElseThrow();
        return new Explanation(
                "Enum values " + values.stream().collect(Collectors.joining(", ")) + " are " + style
                        + ", while most enum values are " + common + ".",
                "Write the constants in one style, or set the text with @JsonValue or @JsonProperty on each constant.");
    }
}
