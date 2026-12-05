// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import static org.assertj.core.api.Assertions.assertThat;

import com.brekquater.api.rules.files.ReportLocations;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConfiguredReportLocationsTest {

    @Test
    void keepsMavensLocationForEveryPropertyThatIsNotSet() {
        BrekquaterApiProperties.Reports unset = new BrekquaterApiProperties.Reports(null, null, null, null, null);

        assertThat(ConfiguredReportLocations.of(unset)).isEqualTo(ReportLocations.mavenDefaults());
    }

    @Test
    void usesEveryConfiguredLocation() {
        BrekquaterApiProperties.Reports configured = new BrekquaterApiProperties.Reports(
                "coverage.xml", List.of("results.xml"), "scan.json", "baseline.yaml", List.of("analysis.sarif"));

        ReportLocations locations = ConfiguredReportLocations.of(configured);

        assertThat(locations.coverage()).contains(Path.of("coverage.xml"));
        assertThat(locations.testResults()).containsExactly(Path.of("results.xml"));
        assertThat(locations.vulnerabilities()).containsExactly(Path.of("scan.json"));
        assertThat(locations.baseline()).contains(Path.of("baseline.yaml"));
        assertThat(locations.staticAnalysis().reports()).containsExactly(Path.of("analysis.sarif"));
    }
}
