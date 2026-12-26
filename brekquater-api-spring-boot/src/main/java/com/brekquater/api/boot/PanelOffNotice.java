// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.boot;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;

/**
 * Says once at startup that the assessment is off and how to see it. Without this, a developer who forgot the
 * {@code local} profile only gets a 404, which does not say why.
 */
final class PanelOffNotice implements ApplicationListener<ApplicationReadyEvent> {

    private static final Log LOGGER = LogFactory.getLog(PanelOffNotice.class);

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        if (PanelExposure.isOffByDefaultIn(event.getApplicationContext().getEnvironment())) {
            LOGGER.info("The Brekquater API assessment is off because the local profile is not active. To see it on "
                    + "your own machine, run with spring.profiles.active=local. To hide this message, set "
                    + PanelExposure.MODE_PROPERTY + "=disabled.");
        }
    }
}
