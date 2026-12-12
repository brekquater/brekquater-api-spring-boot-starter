// SPDX-License-Identifier: Apache-2.0
// Copyright Brekquater

package com.brekquater.api.rules.evidence;

import com.brekquater.api.rules.FailedTest;
import com.brekquater.api.rules.TestResults;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import javax.xml.stream.XMLStreamReader;

/**
 * Reads one JUnit XML report, the {@code TEST-*.xml} format that Surefire and Failsafe write. Test cases are counted
 * from the {@code testcase} elements rather than the suite's summary attributes, so a test that failed and passed
 * on a rerun ({@code flakyFailure}) counts as passed, as Surefire itself treats it.
 */
public final class JunitXmlReport {

    private JunitXmlReport() {}

    public static TestResults read(InputStream input) {
        TestCaseCollector collector = new TestCaseCollector();
        HardenedXml.walk(input, collector);
        return collector.results();
    }

    private static final class TestCaseCollector implements HardenedXml.ElementHandler {

        private static final Set<String> ROOTS = Set.of("testsuite", "testsuites");
        private static final String SUITE = "testsuite";
        private static final String TEST_CASE = "testcase";
        private static final String SKIPPED_ELEMENT = "skipped";
        private static final Set<String> FAILURE_ELEMENTS = Set.of("failure", "error");
        private static final Pattern RULE_ID = Pattern.compile("BQ-[A-Z]{3}-[0-9]{3}");
        private final StringBuilder failureText = new StringBuilder();
        private boolean insideFailure;

        private final List<FailedTest> failed = new ArrayList<>();
        private boolean rootSeen;
        private int tests;
        private int skipped;
        private boolean insideTestCase;
        private FailedTest testCase = new FailedTest("", "");
        private boolean currentFailed;
        private boolean currentSkipped;
        private boolean insideArchitectureSuite;
        private int architectureTests;

        @Override
        public void start(XMLStreamReader element) {
            String name = element.getLocalName();
            requireRoot(name);
            if (name.equals(SUITE)) {
                insideArchitectureSuite = ArchitectureMarks.isArchitectureSuite(attribute(element, "name"));
            } else if (name.equals(TEST_CASE)) {
                testCase = new FailedTest(attribute(element, "classname"), attribute(element, "name"));
                insideTestCase = true;
                currentFailed = false;
                currentSkipped = false;
            } else if (insideTestCase) {
                currentSkipped |= name.equals(SKIPPED_ELEMENT);
                if (FAILURE_ELEMENTS.contains(name)) {
                    fail(element);
                }
            }
        }

        @Override
        public void text(String text) {
            if (insideFailure) {
                failureText.append(text);
            }
        }

        @Override
        public void end(String name) {
            if (FAILURE_ELEMENTS.contains(name) && insideFailure) {
                insideFailure = false;
                markQuotedFindings();
            }
            if (name.equals(TEST_CASE) && insideTestCase) {
                count();
                insideTestCase = false;
            }
        }

        TestResults results() {
            return new TestResults(tests, skipped, failed, architectureTests);
        }

        private void requireRoot(String name) {
            if (!rootSeen && !ROOTS.contains(name)) {
                throw new UnreadableReportException("The file is not a JUnit XML test report.");
            }
            rootSeen = true;
        }

        // A test of the assessment fails by printing what was found: in its message, or in the stack trace when strict
        // mode stops the application. Reporting that test as a finding would make it fail again on its own report.
        private void markQuotedFindings() {
            if (RULE_ID.matcher(failureText).find()) {
                testCase = new FailedTest(
                        testCase.className(),
                        testCase.name(),
                        testCase.architectureViolation(),
                        testCase.brokenRule(),
                        true);
            }
        }

        private void fail(XMLStreamReader element) {
            currentFailed = true;
            String message = attribute(element, "message");
            insideFailure = true;
            failureText.setLength(0);
            failureText.append(message);
            if (ArchitectureMarks.isViolation(attribute(element, "type"), message)) {
                testCase = new FailedTest(
                        testCase.className(), testCase.name(), true, ArchitectureMarks.brokenRule(message));
            }
        }

        private void count() {
            tests++;
            if (currentFailed) {
                failed.add(testCase);
                architectureTests += testCase.architectureViolation() ? 1 : 0;
            } else if (currentSkipped) {
                skipped++;
            } else if (insideArchitectureSuite) {
                architectureTests++;
            }
        }

        private static String attribute(XMLStreamReader element, String name) {
            return Optional.ofNullable(element.getAttributeValue(null, name)).orElse("");
        }
    }
}
