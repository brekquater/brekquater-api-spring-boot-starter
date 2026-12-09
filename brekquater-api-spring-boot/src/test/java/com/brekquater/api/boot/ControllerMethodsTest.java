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

class ControllerMethodsTest {

    private static final String DOCUMENT = """
            {"openapi":"3.1.0","info":{"title":"A","version":"1"},"paths":{
              "/orders":{"get":{"operationId":"list_2","responses":{"200":{"description":"OK"}}}},
              "/orders/{id}":{"get":{"responses":{"200":{"description":"OK"}}}},
              "/customers":{"get":{"responses":{"200":{"description":"OK"}}}}}}""";

    static final class OrdersController {
        void listOrders() {}

        void show() {}
    }

    private static ControllerMethods mapped() throws NoSuchMethodException {
        RequestMappingHandlerMapping mapping = new RequestMappingHandlerMapping();
        OrdersController controller = new OrdersController();
        register(mapping, RequestMappingInfo.paths("/orders").methods(RequestMethod.GET).build(),
                controller, OrdersController.class.getDeclaredMethod("listOrders"));
        register(mapping, RequestMappingInfo.paths("/orders/{id:\\d+}").methods(RequestMethod.GET).build(),
                controller, OrdersController.class.getDeclaredMethod("show"));
        return ControllerMethods.of(Stream.of(mapping));
    }

    private static void register(
            RequestMappingHandlerMapping mapping, RequestMappingInfo info, Object controller, Method method) {
        mapping.registerMapping(info, controller, method);
    }

    private static ApiOperation operation(String method, String path) {
        return ApiDocument.fromJson(DOCUMENT, warning -> {}).orElseThrow().context().operations().stream()
                .filter(candidate -> candidate.method().name().equals(method) && candidate.path().equals(path))
                .findFirst().orElseThrow();
    }

    @Test
    void namesTheControllerAndMethodThatServeAnOperation() throws Exception {
        assertThat(mapped().serving(operation("GET", "/orders"))).contains("OrdersController#listOrders");
    }

    @Test
    void matchesAPathVariableThatTheMappingConstrains() throws Exception {
        assertThat(mapped().serving(operation("GET", "/orders/{id}"))).contains("OrdersController#show");
    }

    @Test
    void saysNothingAboutAnOperationNoMappingServes() throws Exception {
        assertThat(mapped().serving(operation("GET", "/customers"))).isEmpty();
    }

    @Test
    void knowsNoOperationWhenThereAreNoMappings() {
        assertThat(ControllerMethods.NONE.serving(operation("GET", "/orders"))).isEmpty();
    }
}
