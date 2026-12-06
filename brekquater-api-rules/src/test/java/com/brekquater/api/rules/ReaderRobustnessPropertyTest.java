// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules;

import com.brekquater.api.rules.evidence.JacocoXmlReport;
import com.brekquater.api.rules.evidence.JunitXmlReport;
import com.brekquater.api.rules.evidence.SarifLog;
import com.brekquater.api.rules.evidence.UnreadableReportException;
import com.brekquater.api.rules.evidence.VulnerabilityReport;
import com.brekquater.api.rules.openapi.ApiDocument;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

/**
 * Whatever a build leaves in a report file, a reader must either read it or refuse it with
 * {@link UnreadableReportException}. Any other exception would reach the user as a crash of their build.
 */
class ReaderRobustnessPropertyTest {

    private static final String STRUCTURE_CHARACTERS = "{}[]\":,<>/=-_ \n0123456789abcdefnoprstuvx.";

    @FunctionalInterface
    private interface Reading {
        void read(InputStream input);
    }

    @Provide
    Arbitrary<byte[]> anyBytes() {
        return Arbitraries.bytes().array(byte[].class).ofMaxSize(200);
    }

    @Provide
    Arbitrary<byte[]> textShapedLikeStructuredData() {
        return Arbitraries.strings().withChars(STRUCTURE_CHARACTERS).ofMaxLength(120)
                .map(text -> text.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean readsOrRefuses(Reading reading, byte[] content) {
        try {
            reading.read(new ByteArrayInputStream(content));
        } catch (UnreadableReportException refused) {
            return true;
        }
        return true;
    }

    @Property
    boolean openApiDocumentsAreReadOrRefused(@ForAll("anyBytes") byte[] content) {
        return readsOrRefuses(ApiDocument::read, content);
    }

    @Property
    boolean structuredOpenApiTextIsReadOrRefused(@ForAll("textShapedLikeStructuredData") byte[] content) {
        return readsOrRefuses(ApiDocument::read, content);
    }

    @Property
    boolean coverageReportsAreReadOrRefused(@ForAll("textShapedLikeStructuredData") byte[] content) {
        return readsOrRefuses(JacocoXmlReport::read, content);
    }

    @Property
    boolean testResultsAreReadOrRefused(@ForAll("textShapedLikeStructuredData") byte[] content) {
        return readsOrRefuses(JunitXmlReport::read, content);
    }

    @Property
    boolean vulnerabilityReportsAreReadOrRefused(@ForAll("textShapedLikeStructuredData") byte[] content) {
        return readsOrRefuses(VulnerabilityReport::read, content);
    }

    @Property
    boolean staticAnalysisLogsAreReadOrRefused(@ForAll("textShapedLikeStructuredData") byte[] content) {
        return readsOrRefuses(input -> SarifLog.read(input, Path.of("project")), content);
    }

    @Property
    boolean anyBytesAreReadOrRefusedByEveryReader(@ForAll("anyBytes") byte[] content) {
        return readsOrRefuses(JacocoXmlReport::read, content)
                && readsOrRefuses(JunitXmlReport::read, content)
                && readsOrRefuses(VulnerabilityReport::read, content)
                && readsOrRefuses(input -> SarifLog.read(input, Path.of("project")), content);
    }
}
