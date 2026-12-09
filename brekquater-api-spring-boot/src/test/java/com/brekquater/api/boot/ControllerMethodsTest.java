// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.ApiOperation;
import com.brekquater.api.rules.openapi.ApiDocument;
import java.lang.reflect.Method;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.pattern.PathPatternParser;

class ControllerMethodsTest {

    private static final String DOCUMENT = """
            {"openapi":"3.1.0","info":{"title":"A","version":"1"},"paths":{
              "/orders/{id}":{"get":{"responses":{"200":{"description":"OK"}}}},
              "/orders":{"post":{"responses":{"201":{"description":"Created"}}}}}}
            """;

    private final RequestMappingHandlerMapping mapping = new RequestMappingHandlerMapping();

    @Test
    void namesTheControllerAndMethodThatServeAnOperation() throws Exception {
        register("/orders/{id:\\d+}", RequestMethod.GET, "show");

        assertThat(ControllerMethods.of(Stream.of(mapping)).serving(operation("GET", "/orders/{id}")))
                .contains("OrdersController#show");
    }

    @Test
    void namesNothingForAnOperationNoMappingServes() throws Exception {
        register("/orders/{id}", RequestMethod.GET, "show");

        assertThat(ControllerMethods.of(Stream.of(mapping)).serving(operation("POST", "/orders"))).isEmpty();
    }

    @Test
    void namesNothingWhenThereAreNoMappings() {
        assertThat(ControllerMethods.NONE.serving(operation("GET", "/orders/{id}"))).isEmpty();
    }

    private void register(String path, RequestMethod method, String handler) throws Exception {
        RequestMappingInfo.BuilderConfiguration options = new RequestMappingInfo.BuilderConfiguration();
        options.setPatternParser(PathPatternParser.defaultInstance);
        RequestMappingInfo info = RequestMappingInfo.paths(path).methods(method).options(options).build();
        Method target = OrdersController.class.getDeclaredMethod(handler);
        mapping.registerMapping(info, new OrdersController(), target);
    }

    private static ApiOperation operation(String method, String path) {
        return ApiDocument.fromJson(DOCUMENT, warning -> {}).orElseThrow().context().operations().stream()
                .filter(candidate -> candidate.method().name().equals(method) && candidate.path().equals(path))
                .findFirst()
                .orElseThrow();
    }

    static final class OrdersController {
        void show() {}
    }
}
