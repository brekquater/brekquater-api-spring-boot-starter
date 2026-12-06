// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.FileSystemResource;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springdoc.core.properties.SpringDocConfigProperties;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.core.providers.SpringWebProvider;
import org.springdoc.webmvc.ui.SwaggerWelcomeWebMvc;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockHttpServletRequest;

class PanelInjectingIndexTransformerTest {

    private static final String INITIALIZER_SOURCE = "window.onload = function () { /* springdoc */ };\n";

    @TempDir
    Path folder;

    private static final AtomicInteger COUNTER = new AtomicInteger();

    private final SwaggerUiConfigProperties config = new SwaggerUiConfigProperties();
    private final SpringDocConfigProperties springDoc = new SpringDocConfigProperties();
    private final PanelInjectingIndexTransformer transformer = transformerAt("/brekquater/api");

    @Test
    void appendsTheLoaderToTheSwaggerInitializer() throws IOException {
        String script = transform(initializerNamed("swagger-initializer.js"), "/docs");

        assertThat(script)
                .startsWith("window.onload")
                .contains("/* springdoc */")
                .contains("var base = \"/docs/brekquater/api\";");
    }

    @Test
    void leavesOtherFilesUntouched() throws IOException {
        String script = transform(initializerNamed("index.html"), "/docs");

        assertThat(script).isEqualTo(INITIALIZER_SOURCE);
    }

    @Test
    void keepsTheInitializerWhenThePanelPathCannotBeWrittenIntoScript() throws IOException {
        PanelInjectingIndexTransformer unsafe = transformerAt("/bad\"path");

        String script = transform(unsafe, initializerNamed("swagger-initializer.js"), "");

        assertThat(script).isEqualTo(INITIALIZER_SOURCE);
    }

    private String transform(Resource resource, String contextPath) throws IOException {
        return transform(transformer, resource, contextPath);
    }

    private static String transform(PanelInjectingIndexTransformer target, Resource resource, String contextPath)
            throws IOException {
        Resource result = target.transform(request(contextPath), resource, null);
        return new String(result.getContentAsByteArray(), StandardCharsets.UTF_8);
    }

    private Resource initializerNamed(String name) throws IOException {
        Path file = Files.createDirectories(folder.resolve(name + "-" + COUNTER.incrementAndGet()))
                .resolve(name);
        Files.writeString(file, INITIALIZER_SOURCE, StandardCharsets.UTF_8);
        return new FileSystemResource(file);
    }

    private static MockHttpServletRequest request(String contextPath) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", contextPath + "/swagger-ui/index.html");
        request.setContextPath(contextPath);
        return request;
    }

    private PanelInjectingIndexTransformer transformerAt(String basePath) {
        ObjectMapperProvider mappers = new ObjectMapperProvider(springDoc);
        StaticListableBeanFactory beans = new StaticListableBeanFactory();
        beans.addBean("springWebProvider", new SpringWebProvider() {
            @Override
            public String findPathPrefix(SpringDocConfigProperties properties) {
                return "";
            }

            @Override
            public Map<?, ?> getHandlerMethods() {
                return Map.of();
            }

            @Override
            public Set<String> getActivePatterns(Object handler) {
                return Set.of();
            }
        });
        SwaggerWelcomeWebMvc welcome = new SwaggerWelcomeWebMvc(config, springDoc, beans.getBeanProvider(SpringWebProvider.class));
        return new PanelInjectingIndexTransformer(
                new PanelInjectingIndexTransformer.SwaggerUiCollaborators(
                        config, new SwaggerUiOAuthProperties(), welcome, mappers),
                basePath);
    }
}
