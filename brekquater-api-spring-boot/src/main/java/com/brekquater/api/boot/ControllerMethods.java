// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import com.brekquater.api.rules.ApiOperation;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * The controller class and method that serve each operation of the running application, as {@code
 * OrdersController#listOrders}. Spring MVC knows this exactly, while the OpenAPI document only has an
 * {@code operationId} that springdoc derived from the method name.
 */
final class ControllerMethods {

    static final ControllerMethods NONE = new ControllerMethods(Map.of());

    // {id:\d+} in a mapping is {id} in the OpenAPI document.
    private static final Pattern PATH_VARIABLE_CONSTRAINT = Pattern.compile("\\{([^}:]+):[^}]*}");

    private final Map<String, String> byOperation;

    private ControllerMethods(Map<String, String> byOperation) {
        this.byOperation = byOperation;
    }

    static ControllerMethods of(Stream<RequestMappingHandlerMapping> mappings) {
        Map<String, String> byOperation = new HashMap<>();
        mappings.flatMap(mapping -> mapping.getHandlerMethods().entrySet().stream())
                .forEach(entry -> register(entry.getKey(), entry.getValue(), byOperation));
        return new ControllerMethods(Map.copyOf(byOperation));
    }

    /** Returns the controller and method that serve the operation, or empty when no mapping matches it. */
    Optional<String> serving(ApiOperation operation) {
        return Optional.ofNullable(byOperation.get(key(operation.method().name(), operation.path())));
    }

    private static void register(RequestMappingInfo info, HandlerMethod handler, Map<String, String> byOperation) {
        String name = handler.getBeanType().getSimpleName() + "#" + handler.getMethod().getName();
        for (RequestMethod method : info.getMethodsCondition().getMethods()) {
            for (String pattern : info.getPatternValues()) {
                byOperation.putIfAbsent(key(method.name(), withoutConstraints(pattern)), name);
            }
        }
    }

    private static String withoutConstraints(String pattern) {
        return PATH_VARIABLE_CONSTRAINT.matcher(pattern).replaceAll("{$1}");
    }

    private static String key(String method, String path) {
        return method + " " + path;
    }
}
