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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * BQ-NAM-010: the string values of enums are written in one style, which the most common one decides; on a tie the
 * first of UPPER_SNAKE_CASE, snake_case, camelCase, kebab-case and PascalCase wins. A value that is one word, such
 * as {@code open}, {@code Open} or {@code RED}, fits every style and is not read.
 */
public final class EnumValuesShareCasing extends OpenApiRule<EnumValuesShareCasing.StyledEnum> {

    private static final String UPPER_SNAKE = "UPPER_SNAKE_CASE";
    private static final List<String> TIE_ORDER =
            List.of(UPPER_SNAKE, "snake_case", "camelCase", "kebab-case", "PascalCase");
    private static final Pattern UPPER_SNAKE_CHARACTERS = Pattern.compile("[A-Z][A-Z0-9_]*");
    private static final Pattern ONE_WORD = Pattern.compile("[A-Z][A-Z0-9]*|[A-Z][a-z0-9]*");
    private static final String STRING = "string";

    /** One enum, the values of it that have a style, and the style most enums use. */
    record StyledEnum(JsonPointer pointer, List<String> values, String common) {}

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
    protected List<StyledEnum> targets(OpenApiContext document) {
        Map<ApiSchemaNode, List<String>> styled = new LinkedHashMap<>();
        document.schemas().forEach(schema -> styled.put(schema, styledValues(schema)));
        List<String> all = styled.values().stream().flatMap(List::stream).toList();
        if (all.isEmpty()) {
            return List.of();
        }
        String common = mostCommon(all);
        return styled.entrySet().stream()
                .filter(entry -> !entry.getValue().isEmpty())
                .map(entry -> new StyledEnum(entry.getKey().pointer(), entry.getValue(), common))
                .toList();
    }

    @Override
    protected JsonPointer locate(StyledEnum target) {
        return target.pointer();
    }

    @Override
    protected Optional<Explanation> check(StyledEnum target, OpenApiContext document) {
        List<String> others = target.values().stream()
                .filter(value -> !styleOf(value).orElseThrow().equals(target.common()))
                .toList();
        return others.isEmpty() ? Optional.empty() : Optional.of(explain(others, target.common()));
    }

    private static String mostCommon(List<String> values) {
        Map<String, Integer> counts = new HashMap<>();
        values.forEach(value -> counts.merge(styleOf(value).orElseThrow(), 1, Integer::sum));
        return counts.entrySet().stream()
                .max(Comparator.comparing(Map.Entry<String, Integer>::getValue)
                        .thenComparing(entry -> -TIE_ORDER.indexOf(entry.getKey())))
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
        if (ONE_WORD.matcher(value).matches()) {
            return Optional.empty();
        }
        if (isUpperSnake(value)) {
            return Optional.of(UPPER_SNAKE);
        }
        return CaseStyle.of(value).filter(style -> style != CaseStyle.MIXED).map(CaseStyle::label);
    }

    // Plain checks instead of one repeating group, so a long value cannot overflow the regex engine's stack.
    private static boolean isUpperSnake(String value) {
        return UPPER_SNAKE_CHARACTERS.matcher(value).matches()
                && value.contains("_")
                && !value.contains("__")
                && !value.endsWith("_");
    }

    private static Explanation explain(List<String> values, String common) {
        String style = styleOf(values.get(0)).orElseThrow();
        return new Explanation(
                "Enum values " + values.stream().collect(Collectors.joining(", ")) + " are " + style
                        + ", while most enum values are " + common + ".",
                "Write the constants in one style, or set the text with @JsonValue or @JsonProperty on each constant.");
    }
}
