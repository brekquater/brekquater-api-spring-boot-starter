// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;

// The sample reports stand in for the demo's own, which are still being written while these tests run.
@SpringBootTest(
        webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = {
            "brekquater.api.reports.coverage=samples/good/jacoco.xml",
            "brekquater.api.reports.test-results=samples/good",
            "brekquater.api.reports.vulnerabilities=samples/good/osv-scanner.json",
            "brekquater.api.reports.baseline=samples/good/openapi-baseline.json",
            "brekquater.api.reports.static-analysis=samples/good/analysis.sarif"
        })
@ActiveProfiles({"local", "good"})
class GoodApiTest {

    private static final int OK = 200;
    private static final int UNSUPPORTED_MEDIA_TYPE = 415;

    @LocalServerPort
    private int port;

    @Test
    void servesTheOrdersApiAndSwaggerUi() {
        DemoHttpClient http = new DemoHttpClient(port);

        assertThat(http.get("/orders?page=0&size=10").body()).contains("SHIPPED");
        assertThat(http.get("/swagger-ui/index.html").statusCode()).isEqualTo(OK);
    }

    @Test
    void acceptsAPartialUpdateSentAsJsonMergePatch() {
        DemoHttpClient http = new DemoHttpClient(port);

        assertThat(http.patch("/orders/1001", "application/merge-patch+json", "{\"status\":\"CANCELLED\"}").body())
                .contains("\"status\":\"CANCELLED\"");
        assertThat(http.patch("/orders/1001", "application/json", "{\"status\":\"CANCELLED\"}").statusCode())
                .isEqualTo(UNSUPPORTED_MEDIA_TYPE);
    }

    @Test
    void passesEveryRule() {
        JsonNode assessment = new DemoHttpClient(port).assessment();

        assertThat(assessment.get("status").asString()).isEqualTo("ASSESSED");
        assertThat(assessment.get("findings")).isEmpty();
        assertThat(assessment.get("failedRules")).isEmpty();
        assertThat(assessment.get("score").get("overall").asInt()).isEqualTo(100);
        assertThat(assessment.get("securityRating").asString()).isEqualTo("A");
        assertThat(assessment.get("document").get("title").asString()).isEqualTo("Orders API");
    }

    @Test
    void assessesTheBuildEvidenceToo() {
        JsonNode assessment = new DemoHttpClient(port).assessment();

        assertThat(assessment.get("inputs"))
                .extracting(input -> input.get("status").asString())
                .containsOnly("READ");
        assertThat(assessment.get("score").get("assessedCategories").asInt()).isEqualTo(8);
    }

    @Test
    void keepsTheAssessmentEndpointOutOfTheApplicationsOwnDocument() {
        assertThat(new DemoHttpClient(port).get("/v3/api-docs").body())
                .contains("\"/orders\"")
                .doesNotContain("brekquater");
    }
}
