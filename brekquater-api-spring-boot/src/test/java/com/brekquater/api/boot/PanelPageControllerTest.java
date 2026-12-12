// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PanelPageControllerTest {

    private static final String BASE_PATH = "brekquater.api.panel.base-path";

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new PanelPageController())
            .addPlaceholderValue(BASE_PATH, "/brekquater/api")
            .build();

    @Test
    void redirectsTheBasePathToTheStandalonePage() throws Exception {
        mvc.perform(get("/brekquater/api"))
                .andExpect(status().is(302))
                .andExpect(header().string("Location", "http://localhost/brekquater/api/index.html"));
    }

    @Test
    void redirectsTheBasePathWithASlashToTheSamePage() throws Exception {
        mvc.perform(get("/brekquater/api/"))
                .andExpect(status().is(302))
                .andExpect(header().string("Location", "http://localhost/brekquater/api/index.html"));
    }

    @Test
    void servesTheStandalonePageAsHtmlThatMayNotBeCached() throws Exception {
        mvc.perform(get("/brekquater/api/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(header().string("Cache-Control", "no-cache"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void servesTheScriptAsJavaScript() throws Exception {
        mvc.perform(get("/brekquater/api/panel.js"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/javascript"))
                .andExpect(header().string("Cache-Control", "no-cache"));
    }

    @Test
    void servesTheStylesheetAsCss() throws Exception {
        mvc.perform(get("/brekquater/api/panel.css"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/css"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
