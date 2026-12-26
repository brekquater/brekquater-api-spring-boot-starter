// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.env.MockEnvironment;

@ExtendWith(OutputCaptureExtension.class)
class PanelOffNoticeTest {

    private static final String NOTICE = "The Brekquater API assessment is off";

    @Test
    void namesTheProfileThatShowsTheAssessment(CapturedOutput output) {
        startWith(new MockEnvironment());

        assertThat(output).contains(NOTICE, "spring.profiles.active=local");
    }

    @Test
    void staysQuietInTheLocalProfile(CapturedOutput output) {
        MockEnvironment developerMachine = new MockEnvironment();
        developerMachine.setActiveProfiles("local");

        startWith(developerMachine);

        assertThat(output).doesNotContain(NOTICE);
    }

    @Test
    void staysQuietWhenTheModeWasChosen(CapturedOutput output) {
        startWith(new MockEnvironment().withProperty("brekquater.api.panel.mode", "disabled"));

        assertThat(output).doesNotContain(NOTICE);
    }

    private static void startWith(MockEnvironment environment) {
        try (GenericApplicationContext context = new GenericApplicationContext()) {
            context.setEnvironment(environment);
            context.refresh();
            new PanelOffNotice()
                    .onApplicationEvent(new ApplicationReadyEvent(
                            new SpringApplication(), new String[0], context, Duration.ZERO));
        }
    }
}
