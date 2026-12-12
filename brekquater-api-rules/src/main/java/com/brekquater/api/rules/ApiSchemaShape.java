// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * What a schema says about the values it accepts.
 *
 * @param types the declared types; empty when the schema declares none
 * @param format the declared format, if any
 * @param enumValues the allowed values, in document order; empty when the schema is not an enum
 * @param describesValue whether the schema constrains its value at all: a type, a {@code $ref}, properties, items,
 *     an enum, a constant or a composition
 * @param properties what the schema says about its properties
 * @param maxItems the most items an array may have, as {@code maxItems} declares
 * @param maxLength the longest string the schema accepts: its {@code maxLength}, or the length of its string
 *     {@code const}
 * @param boundedBelow whether a number declares a {@code minimum} or {@code exclusiveMinimum}
 * @param boundedAbove whether a number declares a {@code maximum} or {@code exclusiveMaximum}
 */
public record ApiSchemaShape(
        Set<String> types,
        Optional<String> format,
        List<ApiLiteral> enumValues,
        boolean describesValue,
        ApiSchemaProperties properties,
        Optional<Integer> maxItems,
        Optional<Integer> maxLength,
        boolean boundedBelow,
        boolean boundedAbove) {

    public ApiSchemaShape {
        types = Set.copyOf(types);
        Objects.requireNonNull(format, "format");
        enumValues = List.copyOf(enumValues);
        Objects.requireNonNull(properties, "properties");
        Objects.requireNonNull(maxItems, "maxItems");
        Objects.requireNonNull(maxLength, "maxLength");
    }

    /** Creates a shape that declares no number bounds. */
    public ApiSchemaShape(
            Set<String> types,
            Optional<String> format,
            List<ApiLiteral> enumValues,
            boolean describesValue,
            ApiSchemaProperties properties,
            Optional<Integer> maxItems,
            Optional<Integer> maxLength) {
        this(types, format, enumValues, describesValue, properties, maxItems, maxLength, false, false);
    }

    /** Creates a shape that declares no size limits. */
    public ApiSchemaShape(
            Set<String> types,
            Optional<String> format,
            List<ApiLiteral> enumValues,
            boolean describesValue,
            ApiSchemaProperties properties) {
        this(types, format, enumValues, describesValue, properties, Optional.empty(), Optional.empty());
    }
}
