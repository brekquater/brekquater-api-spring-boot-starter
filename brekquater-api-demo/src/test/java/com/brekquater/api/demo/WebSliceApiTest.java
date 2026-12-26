// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.brekquater.api.boot.AutoConfigureBrekquaterApi;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@WebMvcTest(
        properties = {"brekquater.api.strict=true", "brekquater.api.reports.coverage=samples/good/jacoco.xml",
            "brekquater.api.reports.test-results=samples/good",
            "brekquater.api.reports.vulnerabilities=samples/good/osv-scanner.json",
            "brekquater.api.reports.static-analysis=samples/good/analysis.sarif"
        },
        includeFilters = @ComponentScan.Filter(type = FilterType.REGEX, pattern = ".*[.]good[.]ApiDocumentation"))
@AutoConfigureBrekquaterApi
@ActiveProfiles({"local", "good"})
class WebSliceApiTest {

    private final ObjectMapper json = JsonMapper.builder().build();

    @Autowired
    private MockMvc mvc;

    @Test
    void assessesTheApiWithoutStartingTheWholeApplication() throws Exception {
        String body = mvc.perform(get("/brekquater/api/assessment")).andReturn().getResponse().getContentAsString();

        assertThat(json.readTree(body).get("status").asString()).isEqualTo("ASSESSED");
        assertThat(json.readTree(body).get("findings")).isEmpty();
    }
}
