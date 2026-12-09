// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.report;

import java.io.Writer;

/** Writes an assessment in one output format. */
public interface ReportWriter {

    void write(Assessment assessment, Writer output);

    /** Returns the writer of the versioned JSON contract ({@code schemaVersion}). */
    static ReportWriter json() {
        return new JsonReportWriter();
    }

    /** Returns the writer of the compact text an AI agent reads to fix the findings. */
    static ReportWriter agent() {
        return new AgentReportWriter();
    }
}
